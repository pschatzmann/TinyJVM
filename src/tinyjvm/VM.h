// The TinyJVM virtual machine: class loading, linking, object model,
// exceptions and the public embedding API.
#pragma once

#include <algorithm>
#include <new>
#include <string>
#include <unordered_map>
#include <unordered_set>
#include <vector>

#include "Audio.h"
#include "Hal.h"
#include "Log.h"
#include "FileSystem.h"
#ifdef TJVM_FS_POSIX
#include "PosixFileSystem.h"
#endif
#ifdef TJVM_WITH_TLS
// Before the namespace below: the TLS layer uses the C++ standard library.
#include "Tls.h"
#endif
#include "ClassParser.h"
#include "Config.h"
#include "Heap.h"
#include "Psram.h"
#include "Sources.h"
#include "Types.h"

namespace TinyJVM {

/**
 * One activation of a bytecode method. The interpreter keeps these in VM::frames_ instead
 * of the C++ call stack, so a call or return does not recurse.
 */
struct Frame {
  MethodInfo* method;
  Slot* locals;        // first local (the arguments are the first slots)
  Slot* savedTop;      // VM::stackTop_ before this frame was entered
  uint32_t resumePc;   // where the frame continues (the next instruction)
  uint32_t callPc;     // the invoke instruction in this frame (for exception handlers)
  Object* monitor;     // the lock held by a synchronized method (released on exit)
  ClassInfo* initializing;  // the class whose <clinit> this frame runs in the interpreter loop, or null
};

// The result of running bytecode: finished, failed with an exception pending, or
// suspended at a safe point (the thread can be resumed later by the scheduler).
enum class ExecResult { Done, Failed, Yield };

// The states of a green thread (see detail/Threads.h).
enum class ThreadState : uint8_t { Runnable, Sleeping, Waiting, BlockedMonitor, Joining, Terminated };

/**
 * A Java thread. The running thread's context lives in the VM's fields (stack_,
 * frames_, pending_, ...); the others keep it here until they are switched to.
 */
struct JavaThread {
  uint32_t id = 0;
  ThreadState state = ThreadState::Runnable;
  bool started = false;
  bool ownStack = false;          // the value stack was allocated for this thread
  bool blockRequested = false;    // set by a native that suspends the thread after returning
  bool yieldRequested = false;    // set by Thread.yield()
  bool throwOnResume = false;     // resumed to raise InterruptedException
  bool interrupted = false;
  uint32_t execDepth = 0;         // execute() calls on this thread's C stack
  uint32_t initFrames = 0;        // <clinit> frames of this thread in the interpreter loop (no time slicing)
  uint32_t reacquire = 0;         // lock count to restore after wait()
  uint64_t wakeAt = 0;            // ms, for timed sleep/wait/join
  bool timed = false;
  Object* threadObj = nullptr;    // java.lang.Thread
  Object* waitObj = nullptr;      // lock object of a waiting or blocked thread
  uint32_t joinId = 0;            // the thread joined on (its id)
  Slot* sp = nullptr;             // operand stack pointer at a suspension point
  // Saved context.
  std::vector<Frame> frames;
  Slot* stack = nullptr;
  Slot* stackEnd = nullptr;
  Slot* stackTop = nullptr;
  Object* pending = nullptr;
};

/**
 * A monitor held by a thread (kept only while it is held, so objects carry no extra data).
 */
struct MonitorRecord {
  Object* obj;
  JavaThread* owner;
  uint32_t count;
};

/**
 * The virtual machine: it holds the loaded classes, the heap and the threads, and runs the Java code of a program.
 */
class VM {
 public:
  VM();
  // Frees the objects, the threads, the stack and the classes of the VM. The VM cannot be copied.
  ~VM();
  VM(const VM&) = delete;
  VM& operator=(const VM&) = delete;

  // ---- configuration ------------------------------------------------------
  void setOutput(OutputFn fn) { output_ = fn ? fn : defaultOutput; }
  void setClock(MillisFn fn) { clock_ = fn ? fn : defaultMillis; }
  void setDelay(DelayFn fn) { delay_ = fn ? fn : defaultDelay; }
  void setMaxCallDepth(uint32_t depth) { maxDepth_ = depth; }
  // Code swapping: keeps at most `bytes` of bytecode in RAM. The code of the least recently
  // used classes (none of whose methods is running) is written to files in `dir` (through the
  // installed FileSystem) and read back when a method of the class is called. 0 disables it.
  void setCodeBudget(size_t bytes, const char* dir);
  // Swaps out the code of classes that have not run for `uses` calls (0: never). The idle
  // classes are looked for every 256 calls. Their files go to dir.
  void setCodeIdle(uint32_t uses, const char* dir);
  // Optional array swapping (detail/ArraySwap.h): with budget > 0, large arrays are written to
  // files in dir when their payloads exceed the budget. Off by default; call before allocating.
  void setArraySwap(size_t budget, const char* dir, size_t minBytes = TJVM_LARGE_ARRAY_BYTES);
  size_t arrayResident() const { return arrayResident_; }
  uint32_t arrayEvictions() const { return arrayEvictions_; }
  uint32_t arrayReloads() const { return arrayReloads_; }
  size_t codeResident() const { return codeResident_; }
  uint32_t codeEvictions() const { return evictions_; }
  uint32_t codeReloads() const { return reloads_; }
  void setHeapLimit(size_t bytes) { heap_.setLimit(bytes); }
  // Where the bytecode of the classes that load from now on is kept: internal RAM (the default),
  // or PSRAM when the board has it (see Psram.h). Classes already loaded keep their place.
  void setCodeInPsram(bool on) { Psram::codeInPsramFlag() = on; }
  // Sources are consulted in registration order. They are not owned.
  void addClassSource(ClassSource* src) { sources_.push_back(src); }

  // Resources (ClassLoader.getResources): the matches of `path` over all sources, in registration order.
  // A match is identified by its index; findResource returns the bytes of the index-th one. Owned bytes
  // are the caller's to free.
  size_t resourceCount(const char* path) {
    size_t n = 0;
    for (ClassSource* s : sources_) {
      ClassBytes b;
      if (s->fetchResource(path, b)) {
        n++;
        if (b.owned) free(const_cast<uint8_t*>(b.data));
      }
    }
    return n;
  }
  bool findResource(const char* path, size_t index, ClassBytes& out) {
    size_t n = 0;
    for (ClassSource* s : sources_) {
      ClassBytes b;
      if (!s->fetchResource(path, b)) continue;
      if (n++ == index) {
        out = b;
        return true;
      }
      if (b.owned) free(const_cast<uint8_t*>(b.data));
    }
    return false;
  }

  // Binds a method declared `native` in Java code, e.g.
  //   bindNative("Gpio", "write", "(II)V", fn)
  void bindNative(const char* cls, const char* name, const char* desc, NativeFn fn);

  // ---- loading and running ------------------------------------------------
  // Defines a class from raw bytes (linked immediately). Returns nullptr on
  // failure; see lastError().
  ClassInfo* defineClass(const uint8_t* data, size_t len);
  // Finds a class by internal name, loading it from the sources if needed.
  // Does not raise a Java exception on failure.
  ClassInfo* findClass(const char* internalName);
  // findClass for a class that is not loaded yet (the part that can run out of memory).
  ClassInfo* loadClass(const char* internalName);
  // Runs a static method from C++. `args` holds argSlots values; `ret` receives
  // retSlots values. Returns false when an exception is pending.
  bool invokeStatic(const char* cls, const char* name, const char* desc,
                    const Slot* args = nullptr, Slot* ret = nullptr);

  // Runs a static method with no arguments, such as setup() or loop() of a sketch. An uncaught
  // exception is written to the output (see setOutput()) and cleared; returns false then.
  bool runStatic(const char* cls, const char* method);

  bool hasException() const { return pending_ != nullptr; }
  void clearException() { pending_ = nullptr; }
  // The exception being thrown (valid while hasException()).
  Object* pendingException() const { return pending_; }
  // Writes "java.lang.Foo: message" for the pending exception into buf.
  void describeException(char* buf, size_t cap);
  void describeExceptionText(char* buf, size_t cap);  // describeException without the memory checks
  // The reason of the last failed class lookup or definition (for example "class not found: a/B"), or
  // nullptr if there is none. Each class lookup clears it first.
  const char* lastError() const { return lastErrorText_[0] ? lastErrorText_ : nullptr; }
  const char* missingClass() const { return lastMissingClass_; }
  // Sets the text of lastError() (printf style, truncated to the buffer).
  void setError(const char* fmt, ...);
  void clearError() { lastErrorText_[0] = '\0'; }

  // ---- heap ---------------------------------------------------------------
  Heap& heap() { return heap_; }
  void gc() { heap_.collect(); }

  // ---- helpers for natives ------------------------------------------------
  // Raises a Java exception of the given class and returns false.
  bool throwNew(const char* cls, const char* message);
  // Creates a java.lang.String from UTF-8 (or modified UTF-8) text.
  Object* newString(const char* text);
  Object* newStringUtf16(const uint16_t* units, uint32_t count);
  // Copies a String's characters as UTF-8 into buf (NUL terminated).
  size_t stringToUtf8(Object* str, char* buf, size_t cap);
  // Text written by the program (System.out, PrintStream): to the output, or to the capture while one is
  // active (a PrintStream that wraps another stream captures its text, then writes it to that stream).
  void emit(const char* s, size_t n) {
    if (capture_) {
      capture_->append(s, n);
    } else {
      output_(s, n);
    }
  }
  std::string* capture_ = nullptr;
  // Static field storage of a loaded class (nullptr if unknown).
  Slot* staticField(const char* cls, const char* name);
  // Calls o.toString() from C++ (null-safe; Strings are returned as-is).
  bool callToString(Object* o, Object*& out);
  // java.lang.Class mirror of a class (created once, then cached).
  Object* mirrorOf(ClassInfo* c);
  ClassInfo* classOfMirror(Object* mirror);
  // Creates an instance of a loaded class without running its constructor.
  Object* newInstance(ClassInfo* cls);
  Object* newArray(uint8_t elemType, uint32_t length);
  uint32_t millis() { return clock_(); }
  void sleepMs(uint32_t ms);

  /**
   * ---- internals (public so the interpreter and builtins can reach them) --
   */
  struct NativeBinding {
    char* cls;
    char* name;
    char* desc;
    NativeFn fn;
  };

  Heap heap_;
  std::vector<ClassInfo*> classes_;
  std::vector<ClassSource*> sources_;
  std::vector<NativeBinding> natives_;
  std::vector<Object*> pinned_;     // interned strings, never collected
  std::vector<Object*> tempRoots_;  // temporaries held by native code
  Slot* stack_;
  Slot* stackEnd_;
  Slot* stackTop_;  // end of the active frame (scanned by the GC)
  // The native method being called (set before each native call): natives shared by several methods
  // (annotation elements) find out which one they implement from it.
  MethodInfo* currentNative_ = nullptr;
  std::vector<Frame> frames_;  // active bytecode frames of the running thread, innermost last
  std::vector<JavaThread*> threads_;  // all threads, the main thread first
  JavaThread* current_ = nullptr;     // the thread whose context is in the fields above
  JavaThread* main_ = nullptr;
  std::vector<JavaThread*> deadThreads_;  // finished threads, released on the next switch
  uint32_t nextThreadId_ = 2;         // the main thread is 1
  std::vector<MonitorRecord> monitors_;
  uint32_t sliceBudget_ = 0;          // operations left in the running thread's time slice
  size_t threadRoundRobin_ = 0;       // where the scheduler starts looking for a ready thread
  size_t codeBudget_ = 0;             // bytes of bytecode allowed in RAM (0: no swapping)
  size_t codeResident_ = 0;           // bytes of bytecode currently in RAM
  std::string swapDir_;
  uint32_t useClock_ = 0;
  uint32_t nextSwapId_ = 1;
  uint32_t evictions_ = 0;
  uint32_t reloads_ = 0;
  /**
   * Array swapping (detail/ArraySwap.h).
   */
  struct ArrayRecord {
    uint32_t id;     // names the swap file
    size_t bytes;    // payload size
    bool swapped;    // payload is on disk
  };
  static void evictArraysThunk(void* ctx, Heap& h);
  static void finalizeArrayThunk(void* ctx, Object* o);
  static uint8_t* faultArrayThunk(void* ctx, Object* o);
  static void collectArrayCandidate(void* ctx, Object* o);
  void evictArrays(Heap& h);
  bool swapOutArray(Object* o, ArrayRecord& r, Heap& h);
  uint8_t* faultArray(Object* o);
  void finalizeArray(Object* o);
  void collectPins(std::unordered_set<Object*>& pins);
  size_t arrayBudget_ = 0;    // bytes of array payload allowed in RAM (0: no swapping)
  size_t arrayMinBytes_ = 0;  // smallest array that may be swapped
  size_t arrayResident_ = 0;  // bytes of array payload currently in RAM
  std::string arraySwapDir_;
  std::unordered_map<Object*, ArrayRecord> arrayRecords_;
  std::vector<Object*> arrayCandidates_;
  uint32_t nextArrayId_ = 1;
  uint32_t arrayEvictions_ = 0;
  uint32_t arrayReloads_ = 0;

  // Code swapping (detail/CodeSwap.h).
  bool classOnFrame(ClassInfo* c);
  bool swapOutCode(ClassInfo* c);
  bool swapInCode(ClassInfo* c);
  void enforceCodeBudget(ClassInfo* keep);
  void swapIdleCode();
  uint32_t codeIdle_ = 0;  // calls after which an unused class's code is swapped out (0: never)
  bool ensureCode(MethodInfo* m);
  uint32_t maxDepth_;
  Object* pending_;
  Object* oomError_;  // pre-allocated so out-of-memory can always be raised
  char lastErrorText_[160] = {0};
  const char* lastMissingClass_ = nullptr;  // class that failed to link, if any
  bool outOfMemory_ = false;  // findClass failed for lack of memory (OutOfMemoryError pending)
  OutputFn output_;
  MillisFn clock_;
  DelayFn delay_;
  ClassInfo* primArray_[13];
  ClassInfo* clsObject_;
  ClassInfo* clsString_;
  ClassInfo* clsStringBuilder_;
  ClassInfo* clsThrowable_;
  ClassInfo* clsPrintStream_;
  ClassInfo* clsClass_ = nullptr;
  // Threads registered with Runtime.addShutdownHook (GC roots); run by runShutdownHooks().
  std::vector<Object*> shutdownHooks_;
  void runShutdownHooks();
  std::vector<ClassInfo*> primitiveClasses_;  // pseudo classes for int.class etc.

  // Class loading and linking (detail/Runtime.h)
  ClassInfo* loadedClass(const char* name);
  bool throwMissingClass(const char* name);
  ClassInfo* makeShell(const char* name, const char* superName, uint16_t flags);
  ClassInfo* registerClass(ClassInfo* c);
  Object* allocArray(ClassInfo* arrayCls, uint32_t length);
  Object* makeString(Object* charArray);
  bool linkClass(ClassInfo* c);
  bool initClass(ClassInfo* c);
  // The next step of the initialization of `c` in the interpreter loop: 0 when there is nothing to run (c is
  // initialized, or being initialized), 1 with the <clinit> to run next in `clinit` (of `target`: the topmost
  // superclass that is not initialized yet), -1 with an exception pending.
  int nextInitStep(ClassInfo* c, ClassInfo*& target, MethodInfo*& clinit);
  ClassInfo* arrayClassFor(const char* descriptor);
  // Cold paths of the interpreter, out of line (see TJVM_NOINLINE): they format a message and throw.
  TJVM_NOINLINE bool throwIndexOutOfBounds(int32_t index, uint32_t length);
  TJVM_NOINLINE bool throwNegativeArraySize(int32_t size);
  TJVM_NOINLINE bool throwUnsatisfiedLink(const MethodInfo* m);
  // The class of arrays of `element` (anewarray), or null with an exception pending.
  TJVM_NOINLINE ClassInfo* arrayClassOfElement(const ClassInfo* element);
  // Runs a <clinit> that is not bytecode (see the interpreter's class initialization).
  TJVM_NOINLINE bool runNativeClinit(ClassInfo* c, MethodInfo* clinit, Slot* base);
  MethodInfo* findDeclaredMethod(ClassInfo* c, const char* name, const char* desc);
  MethodInfo* findMethod(ClassInfo* c, const char* name, const char* desc);
  MethodInfo* findVirtual(ClassInfo* c, const char* name, const char* desc);
  FieldInfo* findField(ClassInfo* c, const char* name, const char* desc);
  bool isSubclassOf(ClassInfo* c, ClassInfo* target);
  // The element class of a reference array class ("[Lfoo;" -> foo, "[[Lfoo;" -> "[Lfoo;"); null if not loaded.
  ClassInfo* elementClassOf(ClassInfo* arrayClass);
  bool isInstance(Object* o, ClassInfo* target);
  NativeFn lookupNative(const char* cls, const char* name, const char* desc);

  // Constant pool resolution (cached in CpEntry::res)
  ClassInfo* resolveClassRef(ClassInfo* owner, uint16_t idx);
  MethodInfo* resolveMethodRef(ClassInfo* owner, uint16_t idx);
  FieldInfo* resolveFieldRef(ClassInfo* owner, uint16_t idx);
  Object* resolveStringRef(ClassInfo* owner, uint16_t idx);

  // invokedynamic: lambda classes and objects (detail/Lambda.h)
  ClassInfo* lambdaSite(ClassInfo* owner, uint16_t indyIdx);
  Object* newLambda(ClassInfo* owner, uint16_t indyIdx, Slot* captured, uint32_t capturedSlots);
  ClassInfo* lambdaClassFor(const char* ownerName, const std::string& ifaceName, const char* samName,
                            const char* samDesc, const char* siteDesc, MethodInfo* target, uint8_t refKind,
                            ClassInfo* ctorClass);
  Object* newLambdaObject(ClassInfo* c, Slot* captured, uint32_t capturedSlots);
  // invokedynamic string concatenation (StringConcatFactory): the site test, and the string of a site.
  bool isConcatSite(ClassInfo* owner, uint16_t indyIdx) const;
  Object* concatSite(ClassInfo* owner, uint16_t indyIdx, Slot* base, const CpEntry& nt);
  // Method handles (detail/MethodHandles.h): the reference of a signature-polymorphic call, and its call.
  MethodInfo* polymorphicRef(ClassInfo* c, const char* name, const char* desc);
  size_t threadStackSlots_ = TJVM_THREAD_STACK_SLOTS;  // value stack of a new thread (see the constructor)
  std::vector<MethodInfo*> polymorphicRefs_;  // the copies made by polymorphicRef, freed with the VM
  std::vector<void*> mhTargets_;  // the MethodHandleTarget records (detail/MethodHandles.h), freed with the VM
  // The java.io files the program has open (FileSystem handles): the ones it does not close are closed with
  // the VM, because a device can have only a few files open (5 on an ESP32's SD card by default).
  std::vector<int> openFiles_;
  // The strings of the parsed classes, once each (StringPool.h); freed after the classes, with the VM.
  StringPool strings_;
  bool invokePolymorphic(MethodInfo* ref, Slot* base);

  // Execution (detail/Interpreter.h)
  bool invokeMethod(MethodInfo* m, Slot* base);
  // Runs the innermost frame until the frame list shrinks back to `stop` frames. With
  // `resumeSp`, the frame continues at its resume pc with that operand stack pointer.
  // On Done the result is at the frame base; on Failed the exception is pending.
  ExecResult execute(size_t stop, Slot* resumeSp);
  // Pushes a frame for a bytecode method whose arguments start at `base`. `lock` is the
  // monitor a synchronized method holds (already acquired), or null.
  void enterFrame(MethodInfo* m, Slot* base, Object* lock = nullptr);
  // Pops the innermost frame. With `keepResult`, the return slots at its base are kept.
  void leaveFrame(bool keepResult);

  // ---- green threads (detail/Threads.h) ----------------------------------
  // Switches the VM's running context to thread `t`.
  void switchTo(JavaThread* t);
  // Whether `t` can run now (wakes sleepers and joiners whose time has come).
  bool isReady(JavaThread* t);
  // Runs other threads while the current one is blocked. Returns false (with an
  // exception pending) when nothing can ever wake the current thread.
  // Runs the scheduler: `until` (if any) runs until its frames return to `stop` frames
  // (outer), or returns once it is ready to continue (nested).
  bool runThreads(JavaThread* until, size_t stop, bool outer);
  // Suspends the running thread at a safe point when it is on the top-level execute.
  // Returns true when the caller must return ExecResult::Yield.
  bool suspendAt(uint32_t resumePc, uint32_t callPc, Slot* sp, bool canYield);
  // Monitors: acquire for thread `t` (with `count` recursions), and release.
  bool monitorEnter(Object* obj, JavaThread* t, uint32_t count);
  bool monitorExit(Object* obj);
  bool monitorFreeOr(Object* obj, JavaThread* t);
  JavaThread* threadOf(Object* threadObject);
  // Runs every thread that is ready, until none is (threads that sleep or wait keep
  // their state). For sketches: call it from loop() to let the other threads run.
  bool pumpThreads();
  // Waits until every thread but the main one has finished. False on deadlock.
  bool joinAllThreads();
  bool isDaemonThread(JavaThread* t);
  FieldInfo* daemonField_ = nullptr;  // Thread.daemon, looked up on first use
  // Creates a thread for a java.lang.Thread object (its run() method starts it).
  JavaThread* createThread(Object* threadObject);
  JavaThread* threadById(uint32_t id);
  MonitorRecord* findMonitor(Object* obj);
  uint32_t monitorRelease(Object* obj);
  void runSlice(JavaThread* t);
  std::string threadName(JavaThread* t);
  uint64_t earliestWake(JavaThread* until);
  JavaThread* pickReady(JavaThread* until);
  bool waitNested(JavaThread* self);
  // Makes the running thread sleep for ms milliseconds (Arduino delay()).
  void sleepCurrent(uint32_t ms);

  // GC
  static void markRootsThunk(void* ctx, Heap& heap);
  void markRoots(Heap& heap);

 private:
  void installBuiltins();
  friend class ClassBuilder;
};

/**
 * Fluent helper to define classes in C++ (used for the built-in library and
 * for hardware classes that have no Java source).
 *
 *   ClassBuilder(vm, "com/example/Led", "java/lang/Object")
 *       .staticMethod("on", "()V", ledOn)
 *       .done();
 */
class ClassBuilder {
 public:
  ClassBuilder(VM& vm, const char* name, const char* superName, uint16_t flags = ACC_PUBLIC);
  ClassBuilder& implements(const char* interfaceName);
  ClassBuilder& field(const char* name, const char* desc, bool isStatic = false);
  ClassBuilder& method(const char* name, const char* desc, NativeFn fn, bool isStatic = false);
  ClassBuilder& abstractMethod(const char* name, const char* desc);
  ClassInfo* done();

 private:
  VM& vm_;
  ClassInfo* c_;
  void addMethod(const char* name, const char* desc, NativeFn fn, uint16_t flags);
};

// Stores the frames of the running thread in a throwable (Throwable.trace), see Builtins.h.
bool attachStackTraceTo(VM& vm, Object* throwable);

}  // namespace TinyJVM

#include "detail/Runtime.h"
#include "detail/Threads.h"
#include "detail/CodeSwap.h"
#include "detail/ArraySwap.h"
#include "detail/Interpreter.h"
#include "detail/Lambda.h"
#include "detail/MethodHandles.h"
#include "Builtins.h"

namespace TinyJVM {
namespace builtins {
inline void deleteAnnotationClass(void* info);  // detail/Annotations.h (included by Builtins.h)
}  // namespace builtins
namespace detail {

// Frees one class with everything it owns: its lambda info, the info of a generated annotation class,
// then the class itself (freeClass in
// ClassParser.h). Classes are kept for the life of the VM, so this runs only in ~VM().
inline void destroyClass(ClassInfo* c, const StringPool* strings) {
  delete static_cast<LambdaInfo*>(c->lambda);
  if (c->annotation) builtins::deleteAnnotationClass(c->annotation);
  freeClass(c, strings);
}

}  // namespace detail

inline VM::~VM() {
  // The objects first: their finalizers (array swap files) still use the VM's tables.
  heap_.releaseAll();
  if (FileSystem* f = fileSystem()) {
    for (int h : openFiles_) f->close(h);
  }
  for (JavaThread* t : threads_) {
    if (t == main_) continue;  // the main thread runs on the VM's own stack
    if (t->ownStack) free(t->stack);
    delete t;
  }
  for (JavaThread* t : deadThreads_) {
    if (t->ownStack) free(t->stack);
    delete t;
  }
  delete main_;
  free(stack_);
  for (NativeBinding& b : natives_) {
    free(b.cls);
    free(b.name);
    free(b.desc);
  }
  for (ClassInfo* c : classes_) detail::destroyClass(c, &strings_);
  // The pseudo classes of the primitive types (int.class, ...) are kept apart from classes_; a
  // class that is in both lists is freed once, through classes_ above.
  for (ClassInfo* p : primitiveClasses_) {
    if (std::find(classes_.begin(), classes_.end(), p) == classes_.end()) detail::destroyClass(p, &strings_);
  }
  // The call-site copies of MethodHandle.invoke/invokeExact own only their descriptor.
  for (MethodInfo* m : polymorphicRefs_) {
    free(m->desc);
    delete m;
  }
  for (void* t : mhTargets_) free(t);
}

}  // namespace TinyJVM
