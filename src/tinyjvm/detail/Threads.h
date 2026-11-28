// Green threads: the scheduler, thread states and monitors.
//
// All Java threads run inside the interpreter, one at a time, on the single C++ thread
// that hosts the VM. A thread's bytecode state is data (its frame list, value stack and
// operand stack pointer), so switching threads means saving that data and loading
// another thread's. The VM's current-thread fields (stack_, frames_, ...) always hold the
// running thread; switchTo() moves them to and from the JavaThread records.
//
// A thread can be suspended only when its bytecode is running on the outermost execute()
// of its C++ stack (JavaThread::execDepth == 1). Code that is nested inside a native
// method, or inside class initialization, cannot be suspended: while it is blocked, the
// scheduler runs other threads from a nested loop (waitNested) until it can continue.
#pragma once

namespace TinyJVM {

inline void VM::switchTo(JavaThread* t) {
  if (t == current_) return;
  JavaThread* c = current_;
  c->frames.swap(frames_);
  c->stack = stack_;
  c->stackEnd = stackEnd_;
  c->stackTop = stackTop_;
  c->pending = pending_;
  frames_.swap(t->frames);
  stack_ = t->stack;
  stackEnd_ = t->stackEnd;
  stackTop_ = t->stackTop;
  pending_ = t->pending;
  current_ = t;
  // Finished threads are released once their context is no longer running.
  while (!deadThreads_.empty()) {
    JavaThread* d = deadThreads_.back();
    deadThreads_.pop_back();
    if (d->ownStack) free(d->stack);
    delete d;
  }
}

inline JavaThread* VM::createThread(Object* threadObject) {
  JavaThread* t = new JavaThread();
  t->id = nextThreadId_++;
  t->threadObj = threadObject;
  t->stack = static_cast<Slot*>(calloc(TJVM_THREAD_STACK_SLOTS, sizeof(Slot)));
  if (!t->stack) {
    delete t;
    return nullptr;
  }
  t->stackEnd = t->stack + TJVM_THREAD_STACK_SLOTS;
  t->stackTop = t->stack;
  t->ownStack = true;
  threads_.push_back(t);
  return t;
}

inline JavaThread* VM::threadOf(Object* threadObject) {
  for (JavaThread* t : threads_) {
    if (t->threadObj == threadObject) return t;
  }
  return nullptr;
}

inline JavaThread* VM::threadById(uint32_t id) {
  for (JavaThread* t : threads_) {
    if (t->id == id) return t;
  }
  return nullptr;
}

// ---- monitors ----------------------------------------------------------------

inline MonitorRecord* VM::findMonitor(Object* obj) {
  for (MonitorRecord& r : monitors_) {
    if (r.obj == obj) return &r;
  }
  return nullptr;
}

// Acquires the monitor of `obj` for thread `t`, or adds `count` recursions if it already
// owns it. Returns false when another thread owns the monitor.
inline bool VM::monitorEnter(Object* obj, JavaThread* t, uint32_t count) {
  MonitorRecord* r = findMonitor(obj);
  if (!r) {
    monitors_.push_back(MonitorRecord{obj, t, count});
    return true;
  }
  if (r->owner == t) {
    r->count += count;
    return true;
  }
  return false;
}

// Releases one recursion of the current thread's monitor on `obj`.
inline bool VM::monitorExit(Object* obj) {
  MonitorRecord* r = findMonitor(obj);
  if (!r || r->owner != current_) return false;
  if (--r->count == 0) {
    *r = monitors_.back();
    monitors_.pop_back();
  }
  return true;
}

// Releases the monitor of `obj` completely (for wait()) and returns its recursion count.
inline uint32_t VM::monitorRelease(Object* obj) {
  MonitorRecord* r = findMonitor(obj);
  if (!r || r->owner != current_) return 0;
  uint32_t count = r->count;
  *r = monitors_.back();
  monitors_.pop_back();
  return count;
}

// Whether the monitor of `obj` is free, or already owned by `t`.
inline bool VM::monitorFreeOr(Object* obj, JavaThread* t) {
  MonitorRecord* r = findMonitor(obj);
  return !r || r->owner == t;
}

// ---- thread states --------------------------------------------------------

// Whether `t` can run now. This moves threads whose sleep, wait or join has ended to
// the state they continue in.
inline bool VM::isReady(JavaThread* t) {
  for (;;) {
    switch (t->state) {
      case ThreadState::Runnable: {
        if (!t->started) return true;
        return t == current_ ? !frames_.empty() : !t->frames.empty();
      }
      case ThreadState::Sleeping:
        if (millis() < t->wakeAt) return false;
        t->state = ThreadState::Runnable;
        t->timed = false;
        continue;
      case ThreadState::Waiting:
        if (!t->timed || millis() < t->wakeAt) return false;
        t->state = ThreadState::BlockedMonitor;  // a timed-out wait reacquires the lock
        t->timed = false;
        continue;
      case ThreadState::BlockedMonitor: {
        if (!monitorFreeOr(t->waitObj, t)) return false;
        if (t->reacquire > 0) {
          monitorEnter(t->waitObj, t, t->reacquire);
          t->reacquire = 0;
        }
        t->waitObj = nullptr;
        t->state = ThreadState::Runnable;
        return true;
      }
      case ThreadState::Joining: {
        JavaThread* target = t->joinId ? threadById(t->joinId) : nullptr;
        bool timedOut = t->timed && millis() >= t->wakeAt;
        if (target && !timedOut) return false;
        t->state = ThreadState::Runnable;
        t->joinId = 0;
        t->timed = false;
        return true;
      }
      case ThreadState::Terminated:
        return false;
    }
    return false;
  }
}

// Runs the thread's bytecode until it finishes or suspends.
inline void VM::runSlice(JavaThread* t) {
  switchTo(t);
  ExecResult r;
  if (!t->started) {
    t->started = true;
    Object* self = t->threadObj;
    MethodInfo* run = self ? findVirtual(self->cls, "run", "()V") : nullptr;
    if (!run) {
      throwNew("java/lang/AbstractMethodError", "run");
      r = ExecResult::Failed;
    } else {
      stack_[0].ref = self;  // the receiver of run()
      enterFrame(run, stack_);
      r = execute(0, nullptr);
    }
  } else {
    Slot* sp = t->sp;
    t->sp = nullptr;
    r = execute(0, sp);
  }
  if (r == ExecResult::Yield) return;
  if (r == ExecResult::Failed) {
    // An exception that leaves run() ends the thread, as in the JDK.
    char text[256];
    describeException(text, sizeof(text));
    fprintf(stderr, "Exception in thread \"%s\" %s\n", threadName(t).c_str(), text);
    clearException();
  }
  t->state = ThreadState::Terminated;
  for (size_t i = 0; i < threads_.size(); i++) {
    if (threads_[i] == t) {
      threads_[i] = threads_.back();
      threads_.pop_back();
      break;
    }
  }
  deadThreads_.push_back(t);
}

inline std::string VM::threadName(JavaThread* t) {
  if (!t->threadObj) return std::string();
  FieldInfo* f = findField(t->threadObj->cls, "name", "Ljava/lang/String;");
  if (!f || !t->threadObj->fields()[f->slot].ref) return std::string();
  Object* s = t->threadObj->fields()[f->slot].ref;
  std::vector<char> buf(3 * s->fields()[0].ref->length + 1);
  size_t n = stringToUtf8(s, buf.data(), buf.size());
  return std::string(buf.data(), n);
}

// The earliest time at which a sleeping, waiting or joining thread can continue.
inline uint64_t VM::earliestWake(JavaThread* until) {
  uint64_t earliest = 0;
  for (JavaThread* t : threads_) {
    if (t->execDepth != 0 && t != until) continue;  // pinned threads run only when unpinned
    bool timed = t->state == ThreadState::Sleeping || (t->timed && (t->state == ThreadState::Waiting || t->state == ThreadState::Joining));
    if (timed && (earliest == 0 || t->wakeAt < earliest)) earliest = t->wakeAt;
  }
  return earliest;
}

// Picks a ready thread other than `until` that is not suspended inside a nested call.
inline JavaThread* VM::pickReady(JavaThread* until) {
  size_t n = threads_.size();
  for (size_t k = 0; k < n; k++) {
    size_t i = (threadRoundRobin_ + k) % n;
    JavaThread* t = threads_[i];
    if (t == until || t->execDepth != 0) continue;
    if (isReady(t)) {
      threadRoundRobin_ = i + 1;
      return t;
    }
  }
  return nullptr;
}

// The scheduler. `until` (if any) is run until its frames return to `stop` frames (outer
// calls), or until it is ready to continue (nested calls, where it is already on the C++
// stack). Other ready threads run in between.
inline bool VM::runThreads(JavaThread* until, size_t stop, bool outer) {
  for (;;) {
    if (until && isReady(until)) {
      switchTo(until);
      if (!outer) return true;
      Slot* resume = until->sp;
      until->sp = nullptr;
      ExecResult r = execute(stop, resume);
      if (r == ExecResult::Done) return true;
      if (r == ExecResult::Failed) return false;
      continue;  // suspended: other threads may run
    }
    if (JavaThread* other = pickReady(until)) {
      runSlice(other);
      continue;
    }
    uint64_t wake = earliestWake(until);
    if (wake) {
      uint64_t now = millis();
      if (wake > now) sleepMs(static_cast<uint32_t>(wake - now));
      continue;
    }
    // Nothing can run and nothing will wake up: a deadlock.
    if (until) {
      switchTo(until);
      throwNew("java/lang/InternalError", "deadlock: no thread can run");
    } else {
      lastError_ = "deadlock: no thread can run";
    }
    return false;
  }
}

// Puts the running thread to sleep for ms milliseconds (0 yields). The native that calls
// this returns normally; the interpreter then suspends the thread.
inline void VM::sleepCurrent(uint32_t ms) {
  JavaThread* cur = current_;
  if (ms == 0) {
    cur->yieldRequested = true;
    return;
  }
  cur->state = ThreadState::Sleeping;
  cur->timed = true;
  cur->wakeAt = static_cast<uint64_t>(millis()) + ms;
  cur->blockRequested = true;
}

inline bool VM::waitNested(JavaThread* self) { return runThreads(self, 0, false); }

inline bool VM::suspendAt(uint32_t resumePc, uint32_t callPc, Slot* sp, bool canYield) {
  if (!canYield) return false;
  Frame& f = frames_.back();
  f.resumePc = resumePc;
  f.callPc = callPc;
  current_->sp = sp;
  return true;
}

inline bool VM::pumpThreads() {
  bool ran = false;
  while (JavaThread* t = pickReady(nullptr)) {
    runSlice(t);
    ran = true;
  }
  if (ran) switchTo(main_);
  return ran;
}

// A daemon thread does not keep the program running (Thread.setDaemon).
inline bool VM::isDaemonThread(JavaThread* t) {
  Object* thread = t->threadObj;
  if (!thread) return false;
  if (!daemonField_) daemonField_ = findField(thread->cls, "daemon", "Z");
  return daemonField_ && thread->fields()[daemonField_->slot].i != 0;
}

inline bool VM::joinAllThreads() {
  for (;;) {
    // The program ends when the non-daemon threads have finished; daemon threads are then abandoned.
    bool alive = false;
    for (JavaThread* t : threads_) alive = alive || (t != main_ && !isDaemonThread(t));
    if (!alive) break;
    if (!runThreads(nullptr, 0, false)) return false;
  }
  switchTo(main_);
  return true;
}

}  // namespace TinyJVM
