// Bytecode interpreter for the Java 8 instruction set (JVMS chapter 6).
//
// Frames live in one contiguous slot stack: the caller pushes arguments, and
// the callee's locals start exactly at those argument slots. Return values are
// written back over the locals, so no copying is needed on call or return.
//
// invokedynamic is supported for LambdaMetafactory (lambdas and method
// references, see detail/Lambda.h). Other bootstrap methods, such as
// StringConcatFactory (javac for targets >= 9) and altMetafactory, raise
// UnsupportedOperationException. jsr/ret are not implemented (never emitted
// since Java 6).
#pragma once

#include <string>

namespace TinyJVM {
namespace detail {

inline int64_t popLong(Slot*& sp) {
  sp -= 2;
  return slotsToLong(sp);
}
inline void pushLong(Slot*& sp, int64_t v) {
  longToSlots(v, sp);
  sp += 2;
}
inline double popDouble(Slot*& sp) {
  sp -= 2;
  return slotsToDouble(sp);
}
inline void pushDouble(Slot*& sp, double d) {
  doubleToSlots(d, sp);
  sp += 2;
}

inline int32_t readS16(const uint8_t* p) { return static_cast<int16_t>((p[0] << 8) | p[1]); }
inline uint16_t readU16(const uint8_t* p) { return static_cast<uint16_t>((p[0] << 8) | p[1]); }
inline int32_t readS32(const uint8_t* p) {
  return static_cast<int32_t>((static_cast<uint32_t>(p[0]) << 24) |
                              (static_cast<uint32_t>(p[1]) << 16) |
                              (static_cast<uint32_t>(p[2]) << 8) | p[3]);
}

// kind: 0 int, 1 long, 2 float, 3 double, 4 reference
inline void loadLocal(Slot*& sp, const Slot* lv, int kind, uint32_t idx) {
  if (kind == 1 || kind == 3) {
    sp[0] = lv[idx];
    sp[1] = lv[idx + 1];
    sp += 2;
  } else {
    *sp++ = lv[idx];
  }
}

inline void storeLocal(Slot*& sp, Slot* lv, int kind, uint32_t idx) {
  if (kind == 1 || kind == 3) {
    sp -= 2;
    lv[idx] = sp[0];
    lv[idx + 1] = sp[1];
  } else {
    --sp;
    lv[idx] = *sp;
  }
}

// Generic dup family at slot granularity: copies the top `nc` slots and
// inserts the copy below the `nb` slots beneath them. The caller advances sp
// by `nc` afterwards.
inline void dupInsert(Slot* sp, int nc, int nb) {
  Slot t[2];
  for (int i = 0; i < nc; i++) t[i] = sp[-nc + i];
  Slot* base = sp - nc - nb;
  for (int i = nb; i-- > 0;) base[nc + i] = base[i];
  for (int i = 0; i < nc; i++) {
    base[i] = t[i];
    base[nc + nb + i] = t[i];
  }
}

// Float/double to int conversions with Java saturation semantics.
inline int32_t javaD2I(double v) {
  if (v != v) return 0;
  if (v >= 2147483647.0) return INT32_MAX;
  if (v <= -2147483648.0) return INT32_MIN;
  return static_cast<int32_t>(v);
}
inline int64_t javaD2L(double v) {
  if (v != v) return 0;
  if (v >= 9223372036854775807.0) return INT64_MAX;
  if (v <= -9223372036854775808.0) return INT64_MIN;
  return static_cast<int64_t>(v);
}

// Pushes a constant (ldc, ldc_w, ldc2_w). Returns slots pushed or -1 on error.
inline int loadConstant(VM& vm, ClassInfo* owner, uint16_t idx, Slot* dst) {
  CpEntry& e = owner->cp[idx];
  switch (e.tag) {
    case 3:  // Integer
    case 4:  // Float
      dst->u = static_cast<uint32_t>(e.num);
      return 1;
    case 5:  // Long
    case 6:  // Double
      longToSlots(static_cast<int64_t>(e.num), dst);
      return 2;
    case 8: {  // String
      Object* s = vm.resolveStringRef(owner, idx);
      if (!s) return -1;
      dst->ref = s;
      return 1;
    }
    case 7: {  // Class
      ClassInfo* c = vm.resolveClassRef(owner, idx);
      if (!c) return -1;
      Object* m = vm.mirrorOf(c);
      if (!m) return -1;
      dst->ref = m;
      return 1;
    }
    default:
      vm.throwNew("java/lang/UnsupportedOperationException", "ldc of this constant type");
      return -1;
  }
}

// Multi-dimensional array creation (multianewarray). Partially built levels
// are kept reachable through tempRoots_ while the sub-arrays are allocated.
inline Object* makeMultiArray(VM& vm, ClassInfo* arrayCls, const int32_t* counts, int dims) {
  uint32_t len = static_cast<uint32_t>(counts[0]);
  Object* arr = vm.allocArray(arrayCls, len);
  if (!arr || dims == 1) return arr;
  vm.tempRoots_.push_back(arr);
  std::string subName(arrayCls->name + 1);
  ClassInfo* subCls = vm.arrayClassFor(subName.c_str());
  Object** elems = reinterpret_cast<Object**>(arr->data());
  for (uint32_t i = 0; i < len; i++) {
    Object* sub = makeMultiArray(vm, subCls, counts + 1, dims - 1);
    if (!sub) {
      vm.tempRoots_.pop_back();
      return nullptr;
    }
    elems[i] = sub;
  }
  vm.tempRoots_.pop_back();
  return arr;
}

// Whether an array of element type `got` may be used by the array opcode `op` (46..53 loads,
// 79..86 stores). The VM does not verify bytecode, so this is what keeps a mistyped access (say
// baload on an int[]) from reading or writing outside the array.
inline bool arrayOpFits(uint8_t got, int op) {
  switch (op) {
    case 46: case 79: return got == T_INT;
    case 47: case 80: return got == T_LONG;
    case 48: case 81: return got == T_FLOAT;
    case 49: case 82: return got == T_DOUBLE;
    case 50: case 83: return got == T_REF;
    case 51: case 84: return got == T_BYTE || got == T_BOOLEAN;
    case 52: case 85: return got == T_CHAR;
    default: return got == T_SHORT;  // 53 and 86
  }
}

template <typename T>
inline T arrGet(Object* a, uint32_t i) {
  T v;
  memcpy(&v, a->data() + static_cast<size_t>(i) * sizeof(T), sizeof(T));
  return v;
}

template <typename T>
inline void arrSet(Object* a, uint32_t i, T v) {
  memcpy(a->data() + static_cast<size_t>(i) * sizeof(T), &v, sizeof(T));
}

}  // namespace detail

// ---------------------------------------------------------------------------
// Method invocation
// ---------------------------------------------------------------------------
// `base` points at the first argument slot (the receiver for instance
// methods). On success the return value is left at base[0..retSlots-1].
//
// Bytecode calls made by the interpreter do not come through here: they push a
// frame on frames_ and continue in the same loop (see execute). This entry point
// is for native code, class initialization and the embedding API; it runs the
// callee in a nested execute() that returns when the callee's frame is popped.
inline bool VM::invokeMethod(MethodInfo* m, Slot* base) {
  JavaThread* self = current_;
  if (m->flags & ACC_NATIVE) {
    if (!m->native) m->native = lookupNative(m->owner->name, m->name, m->desc);
    if (!m->native) return throwUnsatisfiedLink(m);
    Slot result[2];
    memset(result, 0, sizeof(result));
    currentNative_ = m;
    if (!m->native(*this, base, result)) return false;
    for (uint8_t i = 0; i < m->retSlots; i++) base[i] = result[i];
    // A blocking native called from the embedding API waits here; inside the interpreter,
    // execute() suspends the thread instead.
    if (self->blockRequested && self->execDepth == 0) {
      self->blockRequested = false;
      if (!waitNested(self)) return false;
    }
    return true;
  }
  if (!m->hasCode) return throwNew("java/lang/AbstractMethodError", m->name);
  if (frames_.size() >= maxDepth_) return throwNew("java/lang/StackOverflowError", nullptr);
  Slot* top = base + m->maxLocals + m->maxStack;
  if (top > stackEnd_) return throwNew("java/lang/StackOverflowError", nullptr);
  if (!ensureCode(m)) return false;

  Object* lock = nullptr;
  if (m->flags & ACC_SYNCHRONIZED) {
    lock = (m->flags & ACC_STATIC) ? mirrorOf(m->owner) : base->ref;
    if (!lock) return false;
    while (!monitorEnter(lock, self, 1)) {
      self->state = ThreadState::BlockedMonitor;
      self->waitObj = lock;
      if (!waitNested(self)) return false;
    }
  }
  size_t stop = frames_.size();
  enterFrame(m, base, lock);
  // Outside any running thread, the call runs as the thread's entry through the
  // scheduler, so other threads run while it waits. Inside the interpreter (a native
  // calling back into Java, or class initialization), it nests on the C++ stack.
  if (self->execDepth == 0) return runThreads(self, stop, true);
  return execute(stop, nullptr) == ExecResult::Done;
}

// Pushes the frame of a bytecode method. The arguments are already at `base`; the
// other locals are cleared, so stale values cannot keep objects alive.
inline void VM::enterFrame(MethodInfo* m, Slot* base, Object* lock) {
  uint32_t nargs = m->argSlots + ((m->flags & ACC_STATIC) ? 0u : 1u);
  for (uint32_t i = nargs; i < m->maxLocals; i++) base[i].u = 0;
  Frame f;
  f.method = m;
  f.locals = base;
  f.savedTop = stackTop_;
  f.resumePc = 0;
  f.callPc = 0;
  f.monitor = lock;
  f.initializing = nullptr;
  frames_.push_back(f);
  stackTop_ = base + m->maxLocals + m->maxStack;
}

// Pops the innermost frame. The frame is cleared above the kept return values:
// the collector scans the stack conservatively, so dead temporaries left there
// would keep objects alive. A synchronized method releases its lock here, so returns
// and exceptions both release it.
inline void VM::leaveFrame(bool keepResult) {
  Frame f = frames_.back();
  frames_.pop_back();
  Slot* top = f.locals + f.method->maxLocals + f.method->maxStack;
  uint32_t keep = keepResult ? f.method->retSlots : 0;
  memset(f.locals + keep, 0, static_cast<size_t>(top - (f.locals + keep)) * sizeof(Slot));
  stackTop_ = f.savedTop;
  if (f.monitor) monitorExit(f.monitor);
  if (f.initializing) {
    // the end of a <clinit> run in the loop: a return completes the initialization, an exception fails it
    f.initializing->state = keepResult ? CS_INITIALIZED : CS_ERROR;
    current_->initFrames--;
  }
}

// The cold paths of execute() and invokeMethod(), out of line so that their buffers stay off the C stack of
// the nested calls.
inline bool VM::throwIndexOutOfBounds(int32_t index, uint32_t length) {
  char msg[64];
  snprintf(msg, sizeof(msg), "Index %d out of bounds for length %u", static_cast<int>(index),
           static_cast<unsigned>(length));
  return throwNew("java/lang/ArrayIndexOutOfBoundsException", msg);
}

inline bool VM::throwNegativeArraySize(int32_t size) {
  char msg[16];
  snprintf(msg, sizeof(msg), "%d", static_cast<int>(size));
  return throwNew("java/lang/NegativeArraySizeException", msg);
}

inline bool VM::throwUnsatisfiedLink(const MethodInfo* m) {
  char name[200];
  snprintf(name, sizeof(name), "%s.%s%s", m->owner->name, m->name, m->desc);
  return throwNew("java/lang/UnsatisfiedLinkError", name);
}

// A <clinit> that is not bytecode (a native of the runtime): run through invokeMethod, which calls the native
// without nesting the interpreter.
inline bool VM::runNativeClinit(ClassInfo* c, MethodInfo* clinit, Slot* base) {
  c->state = CS_INITIALIZING;
  if (!invokeMethod(clinit, base)) {
    c->state = CS_ERROR;
    return false;
  }
  c->state = CS_INITIALIZED;
  return true;
}

inline ClassInfo* VM::arrayClassOfElement(const ClassInfo* element) {
  std::string desc = element->name[0] == '[' ? std::string("[") + element->name
                                             : std::string("[L") + element->name + ";";
  return arrayClassFor(desc.c_str());
}

// ---------------------------------------------------------------------------
// The interpreter loop
// ---------------------------------------------------------------------------
// Runs bytecode frames until the frame list is back to `stop` entries. Calls to
// bytecode methods switch the loop's registers to the callee; returns and unwinding
// switch them back. Only native calls (and class initialization, which invokes
// <clinit> through invokeMethod) nest a C++ call.
inline ExecResult VM::execute(size_t stop, Slot* resumeSp) {
  using namespace detail;
  // The running thread is on this C++ stack for the duration of the call.
  JavaThread* self = current_;
  self->execDepth++;
  struct DepthGuard {
    JavaThread* t;
    ~DepthGuard() { t->execDepth--; }
  } depthGuard{self};
  // Only the outermost execute of a thread can suspend it (see detail/Threads.h).
  const bool canYield = self->execDepth == 1;
  bool resumeThrow = self->throwOnResume;
  self->throwOnResume = false;

  MethodInfo* m = nullptr;
  Slot* lv = nullptr;
  ClassInfo* owner = nullptr;
  const uint8_t* code = nullptr;
  uint32_t pc = 0;
  Slot* sp = nullptr;
  uint32_t opPc = 0;

  // Makes the innermost frame current. The caller sets pc and sp afterwards.
  auto load = [&]() {
    const Frame& f = frames_.back();
    m = f.method;
    lv = f.locals;
    owner = m->owner;
    code = m->code;
    pc = f.resumePc;
  };
  load();
  sp = resumeSp ? resumeSp : lv + m->maxLocals;

#define THROWM(cls, msg)            \
  do {                              \
    throwNew((cls), (msg));         \
    goto unwind;                    \
  } while (0)
#define NPE_CHECK(ref)                                              \
  do {                                                              \
    if (!(ref)) THROWM("java/lang/NullPointerException", nullptr); \
  } while (0)
#define IBIN(expr)                       \
  {                                      \
    int32_t b_ = (--sp)->i;              \
    int32_t a_ = (--sp)->i;              \
    (sp++)->i = (expr);                  \
  }                                      \
  break;
#define LBIN(expr)                       \
  {                                      \
    int64_t b_ = popLong(sp);            \
    int64_t a_ = popLong(sp);            \
    pushLong(sp, (expr));                \
  }                                      \
  break;
#define FBIN(expr)                       \
  {                                      \
    float b_ = (--sp)->f;                \
    float a_ = (--sp)->f;                \
    (sp++)->f = (expr);                  \
  }                                      \
  break;
#define DBIN(expr)                       \
  {                                      \
    double b_ = popDouble(sp);           \
    double a_ = popDouble(sp);           \
    pushDouble(sp, (expr));              \
  }                                      \
  break;
#define ISHIFT(expr)                     \
  {                                      \
    int32_t s_ = (--sp)->i & 31;         \
    int32_t a_ = (--sp)->i;              \
    (sp++)->i = (expr);                  \
  }                                      \
  break;
#define LSHIFT(expr)                     \
  {                                      \
    int32_t s_ = (--sp)->i & 63;         \
    int64_t a_ = popLong(sp);            \
    pushLong(sp, (expr));                \
  }                                      \
  break;
// After a native call: a native that blocked the thread (sleep, wait, join) or yielded
// suspends it here, or waits for it when this call is nested.
#define NATIVE_SUSPEND_CHECK(resumeAt)                                          \
  if (self->blockRequested || self->yieldRequested) {                           \
    bool blocked_ = self->blockRequested;                                       \
    self->blockRequested = false;                                               \
    self->yieldRequested = false;                                               \
    if (suspendAt((resumeAt), opPc, sp, canYield)) return ExecResult::Yield;    \
    if (blocked_ && !waitNested(self)) goto unwind;                             \
  }
// Class initialization in the loop: when `cls` is not initialized, the next <clinit> (see nextInitStep) is
// entered as a frame, and the current instruction runs again when it returns. Used before the instruction
// changes the operand stack, so running it again is safe. No C++ recursion, unlike initClass().
#define INIT_IN_LOOP(cls)                                                                  \
  if ((cls)->state != CS_INITIALIZED) {                                                    \
    ClassInfo* ic_ = nullptr;                                                              \
    MethodInfo* ci_ = nullptr;                                                             \
    int r_ = nextInitStep((cls), ic_, ci_);                                                \
    if (r_ < 0) goto unwind;                                                               \
    if (r_ > 0 && ((ci_->flags & ACC_NATIVE) || !ci_->hasCode)) {                          \
      /* a <clinit> implemented in C++: called directly (it does not nest execute()) */    \
      if (!runNativeClinit(ic_, ci_, sp)) goto unwind;                                     \
      next = opPc;                                                                         \
      break;                                                                               \
    }                                                                                      \
    if (r_ > 0) {                                                                          \
      if (frames_.size() >= maxDepth_ || sp + ci_->maxLocals + ci_->maxStack > stackEnd_) { \
        THROWM("java/lang/StackOverflowError", nullptr);                                   \
      }                                                                                    \
      if (!ensureCode(ci_)) goto unwind;                                                   \
      ic_->state = CS_INITIALIZING;                                                        \
      Frame& caller_ = frames_.back();                                                     \
      caller_.resumePc = opPc;                                                             \
      caller_.callPc = opPc;                                                               \
      enterFrame(ci_, sp, nullptr);                                                        \
      frames_.back().initializing = ic_;                                                   \
      self->initFrames++;                                                                  \
      load();                                                                              \
      sp = lv + m->maxLocals;                                                              \
      next = 0;                                                                            \
      break;                                                                               \
    }                                                                                      \
  }
#define BRANCH1(cond)                                                     \
  {                                                                       \
    int32_t v_ = (--sp)->i;                                               \
    next = (cond) ? opPc + readS16(code + opPc + 1) : opPc + 3;           \
  }                                                                       \
  break;
#define BRANCH2(cond)                                                     \
  {                                                                       \
    int32_t b_ = (--sp)->i;                                               \
    int32_t a_ = (--sp)->i;                                               \
    next = (cond) ? opPc + readS16(code + opPc + 1) : opPc + 3;           \
  }                                                                       \
  break;

#if TJVM_EXCEPTIONS
  try {
#endif
  for (;;) {
    opPc = pc;
    uint32_t next = opPc + 1;
    uint8_t op = code[opPc];
    if (resumeThrow) {
      // A thread interrupted while sleeping, waiting or joining raises the exception at
      // the call that blocked it.
      resumeThrow = false;
      opPc = frames_.back().callPc;
      throwNew("java/lang/InterruptedException", nullptr);
      goto unwind;
    }

    switch (op) {
      case 0:  // nop
        break;
      case 1:  // aconst_null
        (sp++)->ref = nullptr;
        break;
      case 2: case 3: case 4: case 5: case 6: case 7: case 8:  // iconst_m1..5
        (sp++)->i = op - 3;
        break;
      case 9: case 10:  // lconst_0/1
        pushLong(sp, op - 9);
        break;
      case 11: case 12: case 13:  // fconst_0..2
        (sp++)->f = static_cast<float>(op - 11);
        break;
      case 14: case 15:  // dconst_0/1
        pushDouble(sp, static_cast<double>(op - 14));
        break;
      case 16:  // bipush
        (sp++)->i = static_cast<int8_t>(code[opPc + 1]);
        next = opPc + 2;
        break;
      case 17:  // sipush
        (sp++)->i = readS16(code + opPc + 1);
        next = opPc + 3;
        break;
      case 18: {  // ldc
        int w = loadConstant(*this, owner, code[opPc + 1], sp);
        if (w < 0) goto unwind;
        sp += w;
        next = opPc + 2;
        break;
      }
      case 19:    // ldc_w
      case 20: {  // ldc2_w
        int w = loadConstant(*this, owner, readU16(code + opPc + 1), sp);
        if (w < 0) goto unwind;
        sp += w;
        next = opPc + 3;
        break;
      }

      // ---- locals --------------------------------------------------------
      case 21: case 22: case 23: case 24: case 25:  // xload idx
        loadLocal(sp, lv, op - 21, code[opPc + 1]);
        next = opPc + 2;
        break;
      case 26: case 27: case 28: case 29: case 30: case 31: case 32: case 33:
      case 34: case 35: case 36: case 37: case 38: case 39: case 40: case 41:
      case 42: case 43: case 44: case 45:  // xload_n
        loadLocal(sp, lv, (op - 26) >> 2, (op - 26) & 3);
        break;
      case 54: case 55: case 56: case 57: case 58:  // xstore idx
        storeLocal(sp, lv, op - 54, code[opPc + 1]);
        next = opPc + 2;
        break;
      case 59: case 60: case 61: case 62: case 63: case 64: case 65: case 66:
      case 67: case 68: case 69: case 70: case 71: case 72: case 73: case 74:
      case 75: case 76: case 77: case 78:  // xstore_n
        storeLocal(sp, lv, (op - 59) >> 2, (op - 59) & 3);
        break;

      // ---- arrays --------------------------------------------------------
      case 46: case 47: case 48: case 49: case 50: case 51: case 52: case 53: {
        int32_t idx = (--sp)->i;
        Object* arr = (--sp)->ref;
        NPE_CHECK(arr);
        if (!arrayOpFits(arr->elemType, op)) {
          THROWM("java/lang/ArrayStoreException", "array element type does not match the instruction");
        }
        if (static_cast<uint32_t>(idx) >= arr->length) {
          throwIndexOutOfBounds(idx, arr->length);
          goto unwind;
        }
        uint32_t i = static_cast<uint32_t>(idx);
        switch (op) {
          case 46: (sp++)->i = arrGet<int32_t>(arr, i); break;   // iaload
          case 47: pushLong(sp, arrGet<int64_t>(arr, i)); break;  // laload
          case 48: (sp++)->f = arrGet<float>(arr, i); break;      // faload
          case 49: pushDouble(sp, arrGet<double>(arr, i)); break;  // daload
          case 50: (sp++)->ref = arrGet<Object*>(arr, i); break;   // aaload
          case 51: (sp++)->i = arrGet<int8_t>(arr, i); break;      // baload
          case 52: (sp++)->i = arrGet<uint16_t>(arr, i); break;    // caload
          default: (sp++)->i = arrGet<int16_t>(arr, i); break;     // saload
        }
        break;
      }
      case 79: case 80: case 81: case 82: case 83: case 84: case 85: case 86: {
        // Value is on top (two slots for long/double), then index, then array.
        int wide = (op == 80 || op == 82);
        Slot* valSlot = wide ? sp - 2 : sp - 1;
        Slot value[2];
        value[0] = valSlot[0];
        if (wide) value[1] = valSlot[1];
        sp = valSlot;
        int32_t idx = (--sp)->i;
        Object* arr = (--sp)->ref;
        NPE_CHECK(arr);
        if (!arrayOpFits(arr->elemType, op)) {
          THROWM("java/lang/ArrayStoreException", "array element type does not match the instruction");
        }
        if (static_cast<uint32_t>(idx) >= arr->length) {
          throwIndexOutOfBounds(idx, arr->length);
          goto unwind;
        }
        uint32_t i = static_cast<uint32_t>(idx);
        switch (op) {
          case 79: arrSet<int32_t>(arr, i, value[0].i); break;   // iastore
          case 80: arrSet<int64_t>(arr, i, slotsToLong(value)); break;  // lastore
          case 81: arrSet<float>(arr, i, value[0].f); break;     // fastore
          case 82: arrSet<double>(arr, i, slotsToDouble(value)); break;  // dastore
          case 83: arrSet<Object*>(arr, i, value[0].ref); break;  // aastore
          case 84:  // bastore (boolean arrays keep only the low bit)
            arrSet<int8_t>(arr, i, static_cast<int8_t>(
                                       arr->elemType == T_BOOLEAN ? (value[0].i & 1) : value[0].i));
            break;
          case 85: arrSet<uint16_t>(arr, i, static_cast<uint16_t>(value[0].i)); break;  // castore
          default: arrSet<int16_t>(arr, i, static_cast<int16_t>(value[0].i)); break;    // sastore
        }
        break;
      }

      // ---- stack ---------------------------------------------------------
      case 87:  // pop
        sp--;
        break;
      case 88:  // pop2
        sp -= 2;
        break;
      case 89:  // dup
        dupInsert(sp, 1, 0);
        sp += 1;
        break;
      case 90:  // dup_x1
        dupInsert(sp, 1, 1);
        sp += 1;
        break;
      case 91:  // dup_x2
        dupInsert(sp, 1, 2);
        sp += 1;
        break;
      case 92:  // dup2
        dupInsert(sp, 2, 0);
        sp += 2;
        break;
      case 93:  // dup2_x1
        dupInsert(sp, 2, 1);
        sp += 2;
        break;
      case 94:  // dup2_x2
        dupInsert(sp, 2, 2);
        sp += 2;
        break;
      case 95: {  // swap
        Slot t = sp[-1];
        sp[-1] = sp[-2];
        sp[-2] = t;
        break;
      }

      // ---- int arithmetic ------------------------------------------------
      case 96: IBIN(static_cast<int32_t>(static_cast<uint32_t>(a_) + static_cast<uint32_t>(b_)))
      case 100: IBIN(static_cast<int32_t>(static_cast<uint32_t>(a_) - static_cast<uint32_t>(b_)))
      case 104: IBIN(static_cast<int32_t>(static_cast<uint32_t>(a_) * static_cast<uint32_t>(b_)))
      case 108: {  // idiv
        int32_t b = (--sp)->i;
        int32_t a = (--sp)->i;
        if (b == 0) THROWM("java/lang/ArithmeticException", "/ by zero");
        (sp++)->i = (b == -1) ? static_cast<int32_t>(0u - static_cast<uint32_t>(a)) : a / b;
        break;
      }
      case 112: {  // irem
        int32_t b = (--sp)->i;
        int32_t a = (--sp)->i;
        if (b == 0) THROWM("java/lang/ArithmeticException", "/ by zero");
        (sp++)->i = (b == -1) ? 0 : a % b;
        break;
      }
      case 116:  // ineg
        sp[-1].i = static_cast<int32_t>(0u - static_cast<uint32_t>(sp[-1].i));
        break;
      case 120: ISHIFT(static_cast<int32_t>(static_cast<uint32_t>(a_) << s_))   // ishl
      case 122: ISHIFT(a_ >> s_)                                                  // ishr
      case 124: ISHIFT(static_cast<int32_t>(static_cast<uint32_t>(a_) >> s_))   // iushr
      case 126: IBIN(a_ & b_)
      case 128: IBIN(a_ | b_)
      case 130: IBIN(a_ ^ b_)
      case 132:  // iinc
        // Java int arithmetic wraps; signed overflow would be undefined in C++.
        lv[code[opPc + 1]].i = static_cast<int32_t>(static_cast<uint32_t>(lv[code[opPc + 1]].i) +
                                                    static_cast<uint32_t>(static_cast<int32_t>(static_cast<int8_t>(code[opPc + 2]))));
        next = opPc + 3;
        break;

      // ---- long arithmetic -----------------------------------------------
      case 97: LBIN(static_cast<int64_t>(static_cast<uint64_t>(a_) + static_cast<uint64_t>(b_)))
      case 101: LBIN(static_cast<int64_t>(static_cast<uint64_t>(a_) - static_cast<uint64_t>(b_)))
      case 105: LBIN(static_cast<int64_t>(static_cast<uint64_t>(a_) * static_cast<uint64_t>(b_)))
      case 109: {  // ldiv
        int64_t b = popLong(sp);
        int64_t a = popLong(sp);
        if (b == 0) THROWM("java/lang/ArithmeticException", "/ by zero");
        pushLong(sp, (b == -1) ? static_cast<int64_t>(0ull - static_cast<uint64_t>(a)) : a / b);
        break;
      }
      case 113: {  // lrem
        int64_t b = popLong(sp);
        int64_t a = popLong(sp);
        if (b == 0) THROWM("java/lang/ArithmeticException", "/ by zero");
        pushLong(sp, (b == -1) ? 0 : a % b);
        break;
      }
      case 117: {  // lneg
        int64_t a = popLong(sp);
        pushLong(sp, static_cast<int64_t>(0ull - static_cast<uint64_t>(a)));
        break;
      }
      case 121: LSHIFT(static_cast<int64_t>(static_cast<uint64_t>(a_) << s_))   // lshl
      case 123: LSHIFT(a_ >> s_)                                                  // lshr
      case 125: LSHIFT(static_cast<int64_t>(static_cast<uint64_t>(a_) >> s_))   // lushr
      case 127: LBIN(a_ & b_)
      case 129: LBIN(a_ | b_)
      case 131: LBIN(a_ ^ b_)

      // ---- float / double arithmetic -------------------------------------
      case 98: FBIN(a_ + b_)
      case 102: FBIN(a_ - b_)
      case 106: FBIN(a_ * b_)
      case 110: FBIN(a_ / b_)
      case 114: FBIN(static_cast<float>(fmod(a_, b_)))
      case 118:  // fneg
        sp[-1].f = -sp[-1].f;
        break;
      case 99: DBIN(a_ + b_)
      case 103: DBIN(a_ - b_)
      case 107: DBIN(a_ * b_)
      case 111: DBIN(a_ / b_)
      case 115: DBIN(fmod(a_, b_))
      case 119: {  // dneg
        double a = popDouble(sp);
        pushDouble(sp, -a);
        break;
      }

      // ---- conversions ---------------------------------------------------
      case 133: {  // i2l
        int32_t a = (--sp)->i;
        pushLong(sp, a);
        break;
      }
      case 134: (sp - 1)->f = static_cast<float>(sp[-1].i); break;  // i2f
      case 135: {                                                   // i2d
        int32_t a = (--sp)->i;
        pushDouble(sp, static_cast<double>(a));
        break;
      }
      case 136: {  // l2i
        int64_t a = popLong(sp);
        (sp++)->i = static_cast<int32_t>(static_cast<uint32_t>(static_cast<uint64_t>(a)));
        break;
      }
      case 137: {  // l2f
        int64_t a = popLong(sp);
        (sp++)->f = static_cast<float>(a);
        break;
      }
      case 138: {  // l2d
        int64_t a = popLong(sp);
        pushDouble(sp, static_cast<double>(a));
        break;
      }
      case 139: {  // f2i
        float a = (--sp)->f;
        (sp++)->i = javaD2I(a);
        break;
      }
      case 140: {  // f2l
        float a = (--sp)->f;
        pushLong(sp, javaD2L(a));
        break;
      }
      case 141: {  // f2d
        float a = (--sp)->f;
        pushDouble(sp, static_cast<double>(a));
        break;
      }
      case 142: {  // d2i
        double a = popDouble(sp);
        (sp++)->i = javaD2I(a);
        break;
      }
      case 143: {  // d2l
        double a = popDouble(sp);
        pushLong(sp, javaD2L(a));
        break;
      }
      case 144: {  // d2f
        double a = popDouble(sp);
        (sp++)->f = static_cast<float>(a);
        break;
      }
      case 145: sp[-1].i = static_cast<int8_t>(sp[-1].i); break;     // i2b
      case 146: sp[-1].i = static_cast<uint16_t>(sp[-1].i); break;   // i2c
      case 147: sp[-1].i = static_cast<int16_t>(sp[-1].i); break;    // i2s

      // ---- comparisons ---------------------------------------------------
      case 148: {  // lcmp
        int64_t b = popLong(sp);
        int64_t a = popLong(sp);
        (sp++)->i = a < b ? -1 : (a > b ? 1 : 0);
        break;
      }
      case 149:    // fcmpl
      case 150: {  // fcmpg
        float b = (--sp)->f;
        float a = (--sp)->f;
        int32_t r;
        if (a != a || b != b) r = (op == 149) ? -1 : 1;
        else r = a < b ? -1 : (a > b ? 1 : 0);
        (sp++)->i = r;
        break;
      }
      case 151:    // dcmpl
      case 152: {  // dcmpg
        double b = popDouble(sp);
        double a = popDouble(sp);
        int32_t r;
        if (a != a || b != b) r = (op == 151) ? -1 : 1;
        else r = a < b ? -1 : (a > b ? 1 : 0);
        (sp++)->i = r;
        break;
      }

      // ---- branches ------------------------------------------------------
      case 153: BRANCH1(v_ == 0)   // ifeq
      case 154: BRANCH1(v_ != 0)   // ifne
      case 155: BRANCH1(v_ < 0)    // iflt
      case 156: BRANCH1(v_ >= 0)   // ifge
      case 157: BRANCH1(v_ > 0)    // ifgt
      case 158: BRANCH1(v_ <= 0)   // ifle
      case 159: BRANCH2(a_ == b_)  // if_icmpeq
      case 160: BRANCH2(a_ != b_)  // if_icmpne
      case 161: BRANCH2(a_ < b_)   // if_icmplt
      case 162: BRANCH2(a_ >= b_)  // if_icmpge
      case 163: BRANCH2(a_ > b_)   // if_icmpgt
      case 164: BRANCH2(a_ <= b_)  // if_icmple
      case 165:                    // if_acmpeq
      case 166: {                  // if_acmpne
        Object* b = (--sp)->ref;
        Object* a = (--sp)->ref;
        bool eq = a == b;
        bool taken = (op == 165) ? eq : !eq;
        next = taken ? opPc + readS16(code + opPc + 1) : opPc + 3;
        break;
      }
      case 167:  // goto
        next = opPc + readS16(code + opPc + 1);
        break;
      case 198:  // ifnull
      case 199: {  // ifnonnull
        Object* r = (--sp)->ref;
        bool taken = (op == 198) ? (r == nullptr) : (r != nullptr);
        next = taken ? opPc + readS16(code + opPc + 1) : opPc + 3;
        break;
      }
      case 200:  // goto_w
        next = opPc + readS32(code + opPc + 1);
        break;
      case 170: {  // tableswitch
        uint32_t base = (opPc + 4) & ~3u;
        int32_t def = readS32(code + base);
        int32_t lo = readS32(code + base + 4);
        int32_t hi = readS32(code + base + 8);
        int32_t key = (--sp)->i;
        int32_t off = def;
        if (key >= lo && key <= hi) {
          off = readS32(code + base + 12 + 4 * static_cast<uint32_t>(static_cast<int64_t>(key) - lo));
        }
        next = opPc + off;
        break;
      }
      case 171: {  // lookupswitch
        uint32_t base = (opPc + 4) & ~3u;
        int32_t def = readS32(code + base);
        int32_t npairs = readS32(code + base + 4);
        int32_t key = (--sp)->i;
        int32_t off = def;
        for (int32_t k = 0; k < npairs; k++) {
          const uint8_t* p = code + base + 8 + 8 * k;
          if (readS32(p) == key) {
            off = readS32(p + 4);
            break;
          }
        }
        next = opPc + off;
        break;
      }

      // ---- returns -------------------------------------------------------
      case 172: case 173: case 174: case 175: case 176: {  // xreturn
        uint8_t n = m->retSlots;
        Slot* callee = lv;
        for (uint8_t i = 0; i < n; i++) lv[i] = sp[-n + i];
        leaveFrame(true);
        if (frames_.size() == stop) return ExecResult::Done;
        load();
        sp = callee + n;
        next = pc;
        break;
      }
      case 177: {  // return
        leaveFrame(true);
        if (frames_.size() == stop) return ExecResult::Done;
        Slot* callee = lv;
        load();
        sp = callee;
        next = pc;
        break;
      }

      // ---- fields --------------------------------------------------------
      case 178: {  // getstatic
        FieldInfo* f = resolveFieldRef(owner, readU16(code + opPc + 1));
        if (!f) goto unwind;
        ClassInfo* oc = f->owner;
        INIT_IN_LOOP(oc);
        for (uint8_t w = 0; w < f->width; w++) sp[w] = oc->statics[f->slot + w];
        sp += f->width;
        next = opPc + 3;
        break;
      }
      case 179: {  // putstatic
        FieldInfo* f = resolveFieldRef(owner, readU16(code + opPc + 1));
        if (!f) goto unwind;
        ClassInfo* oc = f->owner;
        INIT_IN_LOOP(oc);
        sp -= f->width;
        for (uint8_t w = 0; w < f->width; w++) oc->statics[f->slot + w] = sp[w];
        next = opPc + 3;
        break;
      }
      case 180: {  // getfield
        FieldInfo* f = resolveFieldRef(owner, readU16(code + opPc + 1));
        if (!f) goto unwind;
        Object* obj = sp[-1].ref;
        NPE_CHECK(obj);
        Slot* src = obj->fields() + f->slot;
        Slot* dst = sp - 1;
        for (uint8_t w = 0; w < f->width; w++) dst[w] = src[w];
        sp = dst + f->width;
        next = opPc + 3;
        break;
      }
      case 181: {  // putfield
        FieldInfo* f = resolveFieldRef(owner, readU16(code + opPc + 1));
        if (!f) goto unwind;
        Slot* val = sp - f->width;
        Object* obj = (val - 1)->ref;
        NPE_CHECK(obj);
        Slot* dst = obj->fields() + f->slot;
        for (uint8_t w = 0; w < f->width; w++) dst[w] = val[w];
        sp = val - 1;
        next = opPc + 3;
        break;
      }

      // ---- invocation ----------------------------------------------------
      case 182:    // invokevirtual
      case 183:    // invokespecial
      case 184:    // invokestatic
      case 185: {  // invokeinterface
        uint16_t idx = readU16(code + opPc + 1);
        next = opPc + (op == 185 ? 5 : 3);
        MethodInfo* ref = resolveMethodRef(owner, idx);
        if (!ref) goto unwind;
        if (ref->polymorphic) {  // MethodHandle.invoke: the arguments are those of the call site
          Slot* base = sp - ref->argSlots - 1;
          frames_.back().callPc = opPc;  // the line of a stack trace taken by the native
          if (!invokePolymorphic(ref, base)) goto unwind;
          sp = base + ref->retSlots;
          NATIVE_SUSPEND_CHECK(next);
          break;
        }
        if (op == 184) {
          ClassInfo* oc = ref->owner;
          INIT_IN_LOOP(oc);
          Slot* base = sp - ref->argSlots;
          if (ref->flags & ACC_NATIVE || !ref->hasCode) {
            frames_.back().callPc = opPc;  // the line of a stack trace taken by the native
            if (!invokeMethod(ref, base)) goto unwind;
            sp = base + ref->retSlots;
            NATIVE_SUSPEND_CHECK(next);
            break;
          }
          if (frames_.size() >= maxDepth_) THROWM("java/lang/StackOverflowError", nullptr);
          if (base + ref->maxLocals + ref->maxStack > stackEnd_) {
            THROWM("java/lang/StackOverflowError", nullptr);
          }
          if (!ensureCode(ref)) goto unwind;
          Object* lock = nullptr;
          if (ref->flags & ACC_SYNCHRONIZED) {
            lock = (ref->flags & ACC_STATIC) ? mirrorOf(ref->owner) : base->ref;
            NPE_CHECK(lock);
            if (!monitorEnter(lock, self, 1)) {
              // Contended: retry this call when the monitor is free.
              self->state = ThreadState::BlockedMonitor;
              self->waitObj = lock;
              if (suspendAt(opPc, opPc, sp, canYield)) return ExecResult::Yield;
              if (!waitNested(self)) goto unwind;
              next = opPc;
              break;
            }
          }
          Frame& caller = frames_.back();
          caller.resumePc = next;
          caller.callPc = opPc;
          enterFrame(ref, base, lock);
          load();
          sp = lv + m->maxLocals;
          next = 0;
          break;
        } else {
          Slot* base = sp - ref->argSlots - 1;
          Object* recv = base->ref;
          NPE_CHECK(recv);
          MethodInfo* target = ref;
          if (op != 183) {
            CallSite* cs = static_cast<CallSite*>(owner->cp[idx].res);  // set by resolveMethodRef above
            if (cs->cacheCls == recv->cls) {
              target = cs->cacheM;
            } else {
              target = findVirtual(recv->cls, ref->name, ref->desc);
              if (!target) THROWM("java/lang/AbstractMethodError", ref->name);
              cs->cacheCls = recv->cls;
              cs->cacheM = target;
            }
          }
          if (target->flags & ACC_NATIVE || !target->hasCode) {
            frames_.back().callPc = opPc;  // the line of a stack trace taken by the native
            if (!invokeMethod(target, base)) goto unwind;
            sp = base + target->retSlots;
            NATIVE_SUSPEND_CHECK(next);
            break;
          }
          if (frames_.size() >= maxDepth_) THROWM("java/lang/StackOverflowError", nullptr);
          if (base + target->maxLocals + target->maxStack > stackEnd_) {
            THROWM("java/lang/StackOverflowError", nullptr);
          }
          if (!ensureCode(target)) goto unwind;
          Object* lock = nullptr;
          if (target->flags & ACC_SYNCHRONIZED) {
            lock = (target->flags & ACC_STATIC) ? mirrorOf(target->owner) : base->ref;
            NPE_CHECK(lock);
            if (!monitorEnter(lock, self, 1)) {
              self->state = ThreadState::BlockedMonitor;
              self->waitObj = lock;
              if (suspendAt(opPc, opPc, sp, canYield)) return ExecResult::Yield;
              if (!waitNested(self)) goto unwind;
              next = opPc;
              break;
            }
          }
          Frame& caller = frames_.back();
          caller.resumePc = next;
          caller.callPc = opPc;
          enterFrame(target, base, lock);
          load();
          sp = lv + m->maxLocals;
          next = 0;
        }
        break;
      }
      case 186: {  // invokedynamic: a lambda or method reference (see Lambda.h)
        uint16_t idx = readU16(code + opPc + 1);
        next = opPc + 5;
        const CpEntry& nt = owner->cp[owner->cp[idx].b];
        uint8_t capSlots, retSlots, retType;
        parseMethodDescriptor(owner->cp[nt.b].str, capSlots, retSlots, retType);
        Slot* base = sp - capSlots;
        if (isConcatSite(owner, idx)) {  // javac 9+ string concatenation (StringConcatFactory)
          Object* text = concatSite(owner, idx, base, nt);
          if (!text) goto unwind;
          sp = base;
          (sp++)->ref = text;
          break;
        }
        Object* lam = newLambda(owner, idx, base, capSlots);
        if (!lam) goto unwind;
        sp = base;
        (sp++)->ref = lam;
        break;
      }

      // ---- object creation ----------------------------------------------
      case 187: {  // new
        ClassInfo* c = resolveClassRef(owner, readU16(code + opPc + 1));
        if (!c) goto unwind;
        INIT_IN_LOOP(c);
        Object* o = newInstance(c);
        if (!o) goto unwind;
        (sp++)->ref = o;
        next = opPc + 3;
        break;
      }
      case 188: {  // newarray
        int32_t n = (--sp)->i;
        if (n < 0) {
          throwNegativeArraySize(n);
          goto unwind;
        }
        Object* a = newArray(code[opPc + 1], static_cast<uint32_t>(n));
        if (!a) goto unwind;
        (sp++)->ref = a;
        next = opPc + 2;
        break;
      }
      case 189: {  // anewarray
        int32_t n = (--sp)->i;
        if (n < 0) {
          throwNegativeArraySize(n);
          goto unwind;
        }
        ClassInfo* ec = resolveClassRef(owner, readU16(code + opPc + 1));
        if (!ec) goto unwind;
        ClassInfo* ac = arrayClassOfElement(ec);
        if (!ac) goto unwind;
        Object* a = allocArray(ac, static_cast<uint32_t>(n));
        if (!a) goto unwind;
        (sp++)->ref = a;
        next = opPc + 3;
        break;
      }
      case 190: {  // arraylength
        Object* a = sp[-1].ref;
        NPE_CHECK(a);
        sp[-1].i = static_cast<int32_t>(a->length);
        break;
      }
      case 191: {  // athrow
        Object* ex = (--sp)->ref;
        NPE_CHECK(ex);
        pending_ = ex;
        goto unwind;
      }
      case 192: {  // checkcast
        ClassInfo* c = resolveClassRef(owner, readU16(code + opPc + 1));
        if (!c) goto unwind;
        Object* o = sp[-1].ref;
        if (o && !isSubclassOf(o->cls, c)) THROWM("java/lang/ClassCastException", c->name);
        next = opPc + 3;
        break;
      }
      case 193: {  // instanceof
        ClassInfo* c = resolveClassRef(owner, readU16(code + opPc + 1));
        if (!c) goto unwind;
        Object* o = sp[-1].ref;
        sp[-1].i = (o && isSubclassOf(o->cls, c)) ? 1 : 0;
        next = opPc + 3;
        break;
      }
      case 194: {  // monitorenter
        Object* o = sp[-1].ref;
        NPE_CHECK(o);
        if (!monitorEnter(o, self, 1)) {
          // Contended: the instruction is retried when the monitor is free.
          self->state = ThreadState::BlockedMonitor;
          self->waitObj = o;
          if (suspendAt(opPc, opPc, sp, canYield)) return ExecResult::Yield;
          if (!waitNested(self)) goto unwind;
          next = opPc;
          break;
        }
        sp--;
        break;
      }
      case 195: {  // monitorexit
        Object* o = (--sp)->ref;
        NPE_CHECK(o);
        if (!monitorExit(o)) THROWM("java/lang/IllegalMonitorStateException", nullptr);
        break;
      }
      case 196: {  // wide
        uint8_t op2 = code[opPc + 1];
        uint16_t wi = readU16(code + opPc + 2);
        if (op2 == 132) {  // wide iinc
          lv[wi].i = static_cast<int32_t>(static_cast<uint32_t>(lv[wi].i) +
                                          static_cast<uint32_t>(static_cast<int32_t>(readS16(code + opPc + 4))));
          next = opPc + 6;
        } else if (op2 >= 21 && op2 <= 25) {
          loadLocal(sp, lv, op2 - 21, wi);
          next = opPc + 4;
        } else if (op2 >= 54 && op2 <= 58) {
          storeLocal(sp, lv, op2 - 54, wi);
          next = opPc + 4;
        } else {
          THROWM("java/lang/InternalError", "unsupported wide instruction");
        }
        break;
      }
      case 197: {  // multianewarray
        ClassInfo* ac = resolveClassRef(owner, readU16(code + opPc + 1));
        if (!ac) goto unwind;
        int dims = code[opPc + 3];
        Slot* counts = sp - dims;
        for (int d = 0; d < dims; d++) {
          if (counts[d].i < 0) {
            throwNegativeArraySize(counts[d].i);
            goto unwind;
          }
        }
        // Count slots are read as int32 by makeMultiArray; copy them out first.
        int32_t dimCounts[8];
        for (int d = 0; d < dims && d < 8; d++) dimCounts[d] = counts[d].i;
        if (dims > 8) THROWM("java/lang/InternalError", "more than 8 array dimensions");
        Object* a = makeMultiArray(*this, ac, dimCounts, dims);
        if (!a) goto unwind;
        sp = counts;
        (sp++)->ref = a;
        next = opPc + 4;
        break;
      }

      default:
        THROWM("java/lang/InternalError", "unsupported opcode");
    }
    // Time slices: a thread that loops or calls may be switched out (only at the top
    // level of the thread, where it can be suspended).
    // A thread is not switched out while it initializes a class (as when <clinit> ran nested).
    if ((next <= opPc || (op >= 182 && op <= 185)) && canYield && self->initFrames == 0 && threads_.size() > 1 &&
        --sliceBudget_ == 0) {
      sliceBudget_ = TJVM_TIME_SLICE;
      if (suspendAt(next, opPc, sp, canYield)) return ExecResult::Yield;
    }
    pc = next;
    continue;

  unwind:
    {
      // Find a handler covering the faulting instruction (opPc) in this frame. When
      // there is none, the frame is popped and the caller is searched at its invoke
      // instruction. Leaving the entry frame returns false with the exception pending.
      Object* ex = pending_;
      auto abandon = [&]() -> ExecResult {
        while (frames_.size() > stop) leaveFrame(false);
        return ExecResult::Failed;
      };
      if (!ex) return abandon();
      bool handled = false;
      for (uint16_t i = 0; i < m->excCount; i++) {
        const ExceptionEntry& h = m->exc[i];
        if (opPc < h.startPc || opPc >= h.endPc) continue;
        if (h.catchType != 0) {
          ClassInfo* ct = resolveClassRef(owner, h.catchType);
          if (!ct) return abandon();  // NoClassDefFoundError replaces the exception
          if (!isSubclassOf(ex->cls, ct)) continue;
        }
        pending_ = nullptr;
        sp = lv + m->maxLocals;
        (sp++)->ref = ex;
        pc = h.handlerPc;
        handled = true;
        break;
      }
      if (handled) continue;
      leaveFrame(false);
      if (frames_.size() == stop) return ExecResult::Failed;
      load();
      opPc = frames_.back().callPc;
      goto unwind;
    }
  }
#if TJVM_EXCEPTIONS
  } catch (const std::bad_alloc&) {
    // An allocation of the VM failed (a frame, a class, a string, ...): the program gets an OutOfMemoryError
    // and the frames of this call are left, as for any exception that is not caught here.
    pending_ = oomError_;
    while (frames_.size() > stop) leaveFrame(false);
    return ExecResult::Failed;
  }
#endif

#undef THROWM
#undef NPE_CHECK
#undef NATIVE_SUSPEND_CHECK
#undef INIT_IN_LOOP
#undef IBIN
#undef LBIN
#undef FBIN
#undef DBIN
#undef ISHIFT
#undef LSHIFT
#undef BRANCH1
#undef BRANCH2
}

}  // namespace TinyJVM
