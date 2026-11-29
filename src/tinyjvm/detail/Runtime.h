// Runtime support: class loading, linking, initialization, member lookup,
// object allocation, strings, exceptions and GC roots.
#pragma once

namespace TinyJVM {

inline VM::VM()
    : heap_(TJVM_HEAP_BYTES, defaultHeapAlloc, defaultHeapFree),
      stack_(nullptr),
      stackEnd_(nullptr),
      stackTop_(nullptr),
      maxDepth_(TJVM_MAX_CALL_DEPTH),
      pending_(nullptr),
      oomError_(nullptr),
      output_(defaultOutput),
      clock_(defaultMillis),
      delay_(defaultDelay),
      clsObject_(nullptr),
      clsString_(nullptr),
      clsStringBuilder_(nullptr),
      clsThrowable_(nullptr),
      clsPrintStream_(nullptr) {
  for (int i = 0; i < 13; i++) primArray_[i] = nullptr;
#if TJVM_PSRAM_MALLOC_LIMIT >= 0
  // Before the first allocation of the VM, so its metadata goes to PSRAM too (see Config.h).
  Psram::setMallocLimit(TJVM_PSRAM_MALLOC_LIMIT);
#endif
  // The stack sizes: deeper on a board with PSRAM, unless the sketch set them (see Config.h).
  size_t stackSlots = TJVM_STACK_SLOTS;
  threadStackSlots_ = TJVM_THREAD_STACK_SLOTS;
  if (Psram::hardwareAvailable()) {
#if defined(TJVM_STACK_SLOTS_DEFAULT)
    stackSlots = TJVM_PSRAM_STACK_SLOTS;
#endif
#if defined(TJVM_THREAD_STACK_SLOTS_DEFAULT)
    threadStackSlots_ = TJVM_PSRAM_THREAD_STACK_SLOTS;
#endif
#if defined(TJVM_MAX_CALL_DEPTH_DEFAULT)
    maxDepth_ = TJVM_PSRAM_MAX_CALL_DEPTH;
#endif
  }
  stack_ = static_cast<Slot*>(calloc(stackSlots, sizeof(Slot)));
  stackEnd_ = stack_ + stackSlots;
  stackTop_ = stack_;
  // The main thread runs on the VM's own stack.
  main_ = new JavaThread();
  main_->id = 1;
  main_->started = true;
  main_->stack = stack_;
  main_->stackEnd = stackEnd_;
  main_->stackTop = stackTop_;
  threads_.push_back(main_);
  current_ = main_;
  sliceBudget_ = TJVM_TIME_SLICE;
  heap_.setRoots(markRootsThunk, this);
  installBuiltins();
}

// ---------------------------------------------------------------------------
// Class registry
// ---------------------------------------------------------------------------
inline ClassInfo* VM::loadedClass(const char* name) {
  for (ClassInfo* c : classes_) {
    if (strcmp(c->name, name) == 0) return c;
  }
  return nullptr;
}

inline ClassInfo* VM::registerClass(ClassInfo* c) {
  classes_.push_back(c);
  c->codeBytes = 0;
  for (MethodInfo* m : c->methods) {
    if (m->hasCode) c->codeBytes += m->codeLength + m->excCount * sizeof(ExceptionEntry);
  }
  codeResident_ += c->codeBytes;
  // A newly loaded class may push the resident code over the budget: evict others.
  enforceCodeBudget(c);
  return c;
}

inline ClassInfo* VM::makeShell(const char* name, const char* superName, uint16_t flags) {
  ClassInfo* c = new ClassInfo();
  c->name = copyCStr(name);
  c->superName = superName ? copyCStr(superName) : nullptr;
  c->super = nullptr;
  c->flags = flags;
  c->state = CS_LOADED;
  c->arrayElem = T_NONE;
  c->instanceSlots = 0;
  c->staticSlots = 0;
  c->statics = nullptr;
  return c;
}

inline void VM::setError(const char* fmt, ...) {
  va_list ap;
  va_start(ap, fmt);
  vsnprintf(lastErrorText_, sizeof(lastErrorText_), fmt, ap);
  va_end(ap);
}

inline ClassInfo* VM::defineClass(const uint8_t* data, size_t len) {
  clearError();
  const char* err = nullptr;
  ClassInfo* c = parseClassFile(data, len, err, &strings_);
  if (!c) {
    setError("cannot define class: %s", err ? err : "malformed class file");
    return nullptr;
  }
  if (loadedClass(c->name)) {
    setError("duplicate class definition: %s", c->name);
    return nullptr;
  }
  registerClass(c);
  return linkClass(c) ? c : nullptr;
}

inline ClassInfo* VM::findClass(const char* name) {
  clearError();
  if (ClassInfo* c = loadedClass(name)) return linkClass(c) ? c : nullptr;
  if (name[0] == '[') return arrayClassFor(name);
#if TJVM_EXCEPTIONS
  // Loading a class allocates its metadata (constant pool, methods, ...) with new and std::vector: when the
  // memory runs out, that is an OutOfMemoryError for the program, not the end of it.
  try {
    return loadClass(name);
  } catch (const std::bad_alloc&) {
    setError("out of memory while loading class %s", name);
    outOfMemory_ = true;
    pending_ = oomError_;
    return nullptr;
  }
#else
  return loadClass(name);
#endif
}

// findClass for a class that is not loaded yet: from the first source that has it.
inline ClassInfo* VM::loadClass(const char* name) {
  for (ClassSource* src : sources_) {
    ClassBytes bytes = {nullptr, 0, false};
    if (!src->fetch(name, bytes)) continue;
    const char* err = nullptr;
    ClassInfo* c = parseClassFile(bytes.data, bytes.len, err, &strings_);
    if (bytes.owned) free(const_cast<uint8_t*>(bytes.data));
    if (!c) {
      setError("cannot load class %s: %s", name, err ? err : "malformed class file");
      return nullptr;
    }
    if (strcmp(c->name, name) != 0) {
      setError("class file for %s defines %s", name, c->name);
      return nullptr;
    }
    registerClass(c);
    return linkClass(c) ? c : nullptr;
  }
  setError("class not found: %s", name);
  return nullptr;
}

inline ClassInfo* VM::arrayClassFor(const char* desc) {
  if (ClassInfo* c = loadedClass(desc)) return c;
  ClassInfo* c = makeShell(desc, nullptr, ACC_PUBLIC | ACC_FINAL);
  c->super = clsObject_;
  c->state = CS_INITIALIZED;
  c->arrayElem = descriptorToType(desc[1]);
  return registerClass(c);
}

// ---------------------------------------------------------------------------
// Linking: resolve supertypes, lay out fields, run ConstantValue setup.
// ---------------------------------------------------------------------------
inline bool VM::linkClass(ClassInfo* c) {
  if (c->state == CS_ERROR) return false;
  if (c->state >= CS_LINKED) return true;

  if (c->superName && !c->super) {
    c->super = findClass(c->superName);
    if (!c->super) {
      c->state = CS_ERROR;
      setError("cannot link %s: missing superclass %s", c->name, c->superName);
      lastMissingClass_ = c->superName;
      return false;
    }
  }
  if (c->interfaces.size() != c->interfaceNames.size()) {
    c->interfaces.clear();
    for (char* name : c->interfaceNames) {
      ClassInfo* i = findClass(name);
      if (!i) {
        c->state = CS_ERROR;
        setError("cannot link %s: missing interface %s", c->name, name);
        lastMissingClass_ = name;
        return false;
      }
      c->interfaces.push_back(i);
    }
  }

  // Instance layout: superclass slots first, then our own fields.
  uint32_t instSlots = c->super ? c->super->instanceSlots : 0;
  uint32_t statSlots = 0;
  c->refMap.clear();
  if (c->super) c->refMap = c->super->refMap;
  c->staticRefMap.clear();
  for (FieldInfo* f : c->fields) {
    f->owner = c;
    if (f->flags & ACC_STATIC) {
      f->slot = statSlots;
      for (uint8_t w = 0; w < f->width; w++) c->staticRefMap.push_back(f->type == T_REF);
      statSlots += f->width;
    } else {
      f->slot = instSlots;
      for (uint8_t w = 0; w < f->width; w++) c->refMap.push_back(f->type == T_REF);
      instSlots += f->width;
    }
  }
  c->instanceSlots = instSlots;
  c->staticSlots = statSlots;
  c->statics = static_cast<Slot*>(calloc(statSlots ? statSlots : 1, sizeof(Slot)));
  if (!c->statics) {
    c->state = CS_ERROR;
    return false;
  }
  c->state = CS_LINKED;

  // ConstantValue attributes initialize static fields before <clinit> runs.
  for (FieldInfo* f : c->fields) {
    if (!(f->flags & ACC_STATIC) || !f->hasConst) continue;
    Slot* dst = c->statics + f->slot;
    if (f->type == T_REF) {
      Object* s = resolveStringRef(c, f->constIdx);
      if (!s) {
        c->state = CS_ERROR;
        return false;
      }
      dst->ref = s;
    } else if (f->width == 2) {
      longToSlots(static_cast<int64_t>(c->cp[f->constIdx].num), dst);
    } else {
      dst->u = static_cast<uint32_t>(c->cp[f->constIdx].num);
    }
  }
  return true;
}

inline bool VM::initClass(ClassInfo* c) {
  if (!linkClass(c)) {
    throwMissingClass(c->name);
    return false;
  }
  if (c->state == CS_INITIALIZED || c->state == CS_INITIALIZING) return true;
  if (c->state == CS_ERROR) {
    return throwNew("java/lang/NoClassDefFoundError", c->name);
  }
  c->state = CS_INITIALIZING;
  if (c->super && !initClass(c->super)) {
    c->state = CS_ERROR;
    return false;
  }
  if (MethodInfo* clinit = findDeclaredMethod(c, "<clinit>", "()V")) {
    if (!invokeMethod(clinit, stackTop_)) {
      c->state = CS_ERROR;
      return false;
    }
  }
  c->state = CS_INITIALIZED;
  return true;
}

// The interpreter runs <clinit> as a frame of its loop (no C++ recursion, see execute()): this finds the next
// one. The superclasses come first; one without <clinit> is initialized at once.
inline int VM::nextInitStep(ClassInfo* c, ClassInfo*& target, MethodInfo*& clinit) {
  if (!linkClass(c)) {
    throwMissingClass(c->name);
    return -1;
  }
  for (;;) {
    if (c->state == CS_INITIALIZED || c->state == CS_INITIALIZING) return 0;
    if (c->state == CS_ERROR) {
      throwNew("java/lang/NoClassDefFoundError", c->name);
      return -1;
    }
    ClassInfo* t = c;
    while (t->super && t->super->state != CS_INITIALIZED && t->super->state != CS_INITIALIZING) {
      t = t->super;
      if (t->state == CS_ERROR) {
        c->state = CS_ERROR;
        throwNew("java/lang/NoClassDefFoundError", c->name);
        return -1;
      }
    }
    MethodInfo* m = findDeclaredMethod(t, "<clinit>", "()V");
    if (!m) {
      t->state = CS_INITIALIZED;
      continue;
    }
    target = t;
    clinit = m;
    return 1;
  }
}

// ---------------------------------------------------------------------------
// Member lookup
// ---------------------------------------------------------------------------
inline MethodInfo* VM::findDeclaredMethod(ClassInfo* c, const char* name, const char* desc) {
  for (MethodInfo* m : c->methods) {
    if (strcmp(m->name, name) == 0 && strcmp(m->desc, desc) == 0) return m;
  }
  return nullptr;
}

inline static MethodInfo* findDefaultInInterface(VM& vm, ClassInfo* iface,
                                                 const char* name, const char* desc) {
  if (MethodInfo* m = vm.findDeclaredMethod(iface, name, desc)) {
    if (m->hasCode || m->native) return m;
  }
  for (ClassInfo* parent : iface->interfaces) {
    if (MethodInfo* m = findDefaultInInterface(vm, parent, name, desc)) return m;
  }
  return nullptr;
}

// Superclass chain first (so overriding methods win), then default methods.
// Abstract interface declarations are accepted too: an interface-typed call
// site resolves to the declaration, and dispatch picks the implementation.
static inline MethodInfo* findAnyInInterface(VM& vm, ClassInfo* iface, const char* name,
                                             const char* desc) {
  if (MethodInfo* m = vm.findDeclaredMethod(iface, name, desc)) return m;
  for (ClassInfo* parent : iface->interfaces) {
    if (MethodInfo* m = findAnyInInterface(vm, parent, name, desc)) return m;
  }
  return nullptr;
}

inline MethodInfo* VM::findMethod(ClassInfo* c, const char* name, const char* desc) {
  for (ClassInfo* k = c; k; k = k->super) {
    if (MethodInfo* m = findDeclaredMethod(k, name, desc)) return m;
  }
  for (ClassInfo* k = c; k; k = k->super) {
    for (ClassInfo* i : k->interfaces) {
      if (MethodInfo* m = findDefaultInInterface(*this, i, name, desc)) return m;
    }
  }
  for (ClassInfo* k = c; k; k = k->super) {
    for (ClassInfo* i : k->interfaces) {
      if (MethodInfo* m = findAnyInInterface(*this, i, name, desc)) return m;
    }
  }
  return nullptr;
}

inline MethodInfo* VM::findVirtual(ClassInfo* c, const char* name, const char* desc) {
  return findMethod(c, name, desc);
}

inline FieldInfo* VM::findField(ClassInfo* c, const char* name, const char* desc) {
  for (ClassInfo* k = c; k; k = k->super) {
    for (FieldInfo* f : k->fields) {
      if (strcmp(f->name, name) == 0 && strcmp(f->desc, desc) == 0) return f;
    }
    for (ClassInfo* i : k->interfaces) {
      if (FieldInfo* f = findField(i, name, desc)) return f;
    }
  }
  return nullptr;
}

inline ClassInfo* VM::elementClassOf(ClassInfo* arrayClass) {
  const char* d = arrayClass->name + 1;  // skip the '['
  std::string name;
  if (*d == 'L') {
    size_t len = strlen(d + 1);
    if (len == 0 || d[len] != ';') return nullptr;
    name.assign(d + 1, len - 1);  // the name, without the ';' at the end
  } else if (*d == '[') {
    name = d;
  } else {
    return nullptr;
  }
  return loadedClass(name.c_str());
}

inline bool VM::isSubclassOf(ClassInfo* c, ClassInfo* target) {
  if (!c || !target) return false;
  if (c == target) return true;
  if (c->arrayElem != T_NONE) {
    if (target->arrayElem != T_NONE) {
      if (strcmp(c->name, target->name) == 0) return true;
      if (c->arrayElem != T_REF || target->arrayElem != T_REF) return false;
      // Every reference array is an Object[].
      if (strcmp(target->name, "[Ljava/lang/Object;") == 0) return true;
      // Covariance: S[] is a subtype of T[] when S is a subtype of T (as on the JVM).
      ClassInfo* ce = elementClassOf(c);
      ClassInfo* te = elementClassOf(target);
      return ce && te && isSubclassOf(ce, te);
    }
    return target == clsObject_;
  }
  if (c->super && isSubclassOf(c->super, target)) return true;
  for (ClassInfo* i : c->interfaces) {
    if (isSubclassOf(i, target)) return true;
  }
  return false;
}

inline bool VM::isInstance(Object* o, ClassInfo* target) {
  return o && isSubclassOf(o->cls, target);
}

inline NativeFn VM::lookupNative(const char* cls, const char* name, const char* desc) {
  for (const NativeBinding& b : natives_) {
    if (strcmp(b.cls, cls) == 0 && strcmp(b.name, name) == 0 && strcmp(b.desc, desc) == 0) {
      return b.fn;
    }
  }
  return nullptr;
}

inline void VM::bindNative(const char* cls, const char* name, const char* desc, NativeFn fn) {
  NativeBinding b;
  b.cls = copyCStr(cls);
  b.name = copyCStr(name);
  b.desc = copyCStr(desc);
  b.fn = fn;
  natives_.push_back(b);
}

// ---------------------------------------------------------------------------
// Constant pool resolution. Results are cached in CpEntry::res. On failure a
// Java exception is raised and nullptr is returned.
// ---------------------------------------------------------------------------
// NoClassDefFoundError for `name`. When the class exists but its supertypes
// do not, the message names the missing supertype (the cause of the failure).
inline bool VM::throwMissingClass(const char* name) {
  if (outOfMemory_ || pending_ == oomError_) {
    // findClass (perhaps of a supertype) ran out of memory: the OutOfMemoryError is pending, and a message
    // would need memory too
    outOfMemory_ = false;
    pending_ = oomError_;
    return false;
  }
  std::string message = name;
  if (lastMissingClass_) message += std::string(" (missing supertype: ") + lastMissingClass_ + ")";
  return throwNew("java/lang/NoClassDefFoundError", message.c_str());
}

inline ClassInfo* VM::resolveClassRef(ClassInfo* owner, uint16_t idx) {
  CpEntry& e = owner->cp[idx];
  if (e.res) return static_cast<ClassInfo*>(e.res);
  const char* name = owner->cp[e.a].str;
  ClassInfo* c = findClass(name);
  if (!c) {
    std::string what = std::string(name) + " (referenced from " + owner->name + ")";
    if (lastMissingClass_) what += std::string(", missing supertype ") + lastMissingClass_;
    throwNew("java/lang/NoClassDefFoundError", what.c_str());
    return nullptr;
  }
  e.res = c;
  return c;
}

inline MethodInfo* VM::resolveMethodRef(ClassInfo* owner, uint16_t idx) {
  CpEntry& e = owner->cp[idx];
  if (e.res) return static_cast<CallSite*>(e.res)->method;
  ClassInfo* c = resolveClassRef(owner, e.a);
  if (!c) return nullptr;
  const CpEntry& nt = owner->cp[e.b];
  const char* name = owner->cp[nt.a].str;
  const char* desc = owner->cp[nt.b].str;
  MethodInfo* m = nullptr;
  if (strcmp(c->name, "java/lang/invoke/MethodHandle") == 0 &&
      (strcmp(name, "invoke") == 0 || strcmp(name, "invokeExact") == 0)) {
    // Signature-polymorphic: the reference takes the call site's descriptor, whatever it is.
    m = polymorphicRef(c, name, desc);
  } else {
    m = findMethod(c, name, desc);
  }
  if (!m) {
    std::string what = std::string(c->name) + "." + name + desc;
    throwNew("java/lang/NoSuchMethodError", what.c_str());
    return nullptr;
  }
  e.res = new CallSite{m, nullptr, nullptr};
  return m;
}

inline FieldInfo* VM::resolveFieldRef(ClassInfo* owner, uint16_t idx) {
  CpEntry& e = owner->cp[idx];
  if (e.res) return static_cast<FieldInfo*>(e.res);
  ClassInfo* c = resolveClassRef(owner, e.a);
  if (!c) return nullptr;
  const CpEntry& nt = owner->cp[e.b];
  const char* name = owner->cp[nt.a].str;
  const char* desc = owner->cp[nt.b].str;
  FieldInfo* f = findField(c, name, desc);
  if (!f) {
    std::string what = std::string(c->name) + "." + name + " " + desc;
    throwNew("java/lang/NoSuchFieldError", what.c_str());
    return nullptr;
  }
  e.res = f;
  return f;
}

inline Object* VM::resolveStringRef(ClassInfo* owner, uint16_t idx) {
  CpEntry& e = owner->cp[idx];
  if (e.res) return static_cast<Object*>(e.res);
  Object* s = newString(owner->cp[e.a].str);
  if (!s) return nullptr;
  pinned_.push_back(s);  // literals are interned and never collected
  e.res = s;
  return s;
}

// ---------------------------------------------------------------------------
// Allocation
// ---------------------------------------------------------------------------
inline Object* VM::newInstance(ClassInfo* cls) {
  Object* o = heap_.allocate(cls, cls->instanceSlots * sizeof(Slot), false, 0, 0);
  if (!o) pending_ = oomError_;
  return o;
}

inline Object* VM::allocArray(ClassInfo* arrayCls, uint32_t length) {
  uint8_t et = arrayCls->arrayElem;
  uint64_t bytes = static_cast<uint64_t>(length) * elemSize(et);
  if (bytes > 0x7FFFFFFFu) {
    pending_ = oomError_;
    return nullptr;
  }
  Object* o = nullptr;
  if (arrayBudget_ && et != T_CHAR && bytes >= arrayMinBytes_) {
    o = heap_.allocateExternal(arrayCls, static_cast<size_t>(bytes), et, length);
    if (o) {
      arrayRecords_[o] = ArrayRecord{nextArrayId_++, static_cast<size_t>(bytes), false};
      arrayResident_ += static_cast<size_t>(bytes);
    }
  } else {
    o = heap_.allocate(arrayCls, static_cast<size_t>(bytes), true, et, length);
  }
  if (!o) pending_ = oomError_;
  return o;
}

inline Object* VM::newArray(uint8_t elemType, uint32_t length) {
  ClassInfo* cls = elemType == T_REF ? arrayClassFor("[Ljava/lang/Object;")
                                     : primArray_[elemType];
  return allocArray(cls, length);
}

// Wraps a char[] into a java.lang.String instance (field 0 is `value`).
inline Object* VM::makeString(Object* chars) {
  tempRoots_.push_back(chars);
  Object* s = newInstance(clsString_);
  tempRoots_.pop_back();
  if (!s) return nullptr;
  s->fields()[0].ref = chars;
  return s;
}

inline Object* VM::newStringUtf16(const uint16_t* units, uint32_t count) {
  Object* arr = allocArray(primArray_[T_CHAR], count);
  if (!arr) return nullptr;
  if (count) memcpy(arr->data(), units, count * sizeof(uint16_t));
  return makeString(arr);
}

inline Object* VM::newString(const char* text) {
  uint32_t n = decodeMutf8(text, nullptr);
  Object* arr = allocArray(primArray_[T_CHAR], n);
  if (!arr) return nullptr;
  decodeMutf8(text, reinterpret_cast<uint16_t*>(arr->data()));
  return makeString(arr);
}

inline size_t VM::stringToUtf8(Object* str, char* buf, size_t cap) {
  if (cap == 0) return 0;
  size_t out = 0;
  Object* arr = str ? str->fields()[0].ref : nullptr;
  if (!arr) {
    const char* nul = "null";
    for (size_t i = 0; nul[i] && out + 1 < cap; i++) buf[out++] = nul[i];
    buf[out] = 0;
    return out;
  }
  const uint16_t* units = reinterpret_cast<const uint16_t*>(arr->data());
  for (uint32_t i = 0; i < arr->length; i++) {
    uint32_t c = units[i];
    uint32_t need = c < 0x80 ? 1 : (c < 0x800 ? 2 : 3);
    if (out + need + 1 > cap) break;
    if (need == 1) {
      buf[out++] = static_cast<char>(c);
    } else if (need == 2) {
      buf[out++] = static_cast<char>(0xC0 | (c >> 6));
      buf[out++] = static_cast<char>(0x80 | (c & 0x3F));
    } else {
      buf[out++] = static_cast<char>(0xE0 | (c >> 12));
      buf[out++] = static_cast<char>(0x80 | ((c >> 6) & 0x3F));
      buf[out++] = static_cast<char>(0x80 | (c & 0x3F));
    }
  }
  buf[out] = 0;
  return out;
}

inline Slot* VM::staticField(const char* cls, const char* name) {
  ClassInfo* c = findClass(cls);
  if (!c) return nullptr;
  for (FieldInfo* f : c->fields) {
    if ((f->flags & ACC_STATIC) && strcmp(f->name, name) == 0) return c->statics + f->slot;
  }
  return nullptr;
}

// ---------------------------------------------------------------------------
// Exceptions
// ---------------------------------------------------------------------------
inline bool VM::throwNew(const char* cls, const char* message) {
  ClassInfo* c = findClass(cls);
  if (!c) c = clsThrowable_;
  if (!message) {
    Object* ex = newInstance(c);
    pending_ = ex ? ex : oomError_;
    if (ex) attachStackTraceTo(*this, ex);
    return false;
  }
  Object* ex = heap_.allocate(c, c->instanceSlots * sizeof(Slot), false, 0, 0);
  if (!ex) {
    pending_ = oomError_;
    return false;
  }
  tempRoots_.push_back(ex);
  Object* msg = newString(message);
  tempRoots_.pop_back();
  if (msg) ex->fields()[0].ref = msg;  // Throwable.message is field 0
  pending_ = ex;
  attachStackTraceTo(*this, ex);
  return false;
}

inline void VM::describeException(char* buf, size_t cap) {
  if (cap == 0) return;
  buf[0] = 0;
  if (!pending_) return;
  if (pending_ == oomError_) {
    // no Java code and no allocations: there may be no memory left
    snprintf(buf, cap, "java.lang.OutOfMemoryError");
    return;
  }
#if TJVM_EXCEPTIONS
  Object* pending = pending_;
  try {
    describeExceptionText(buf, cap);
  } catch (const std::bad_alloc&) {
    pending_ = pending;  // the exception stays pending; its text needed more memory than there is
    snprintf(buf, cap, "%s (no memory for its message)", pending->cls->name);
  }
#else
  describeExceptionText(buf, cap);
#endif
}

inline void VM::describeExceptionText(char* buf, size_t cap) {
  std::string name = pending_->cls->name;
  for (char& ch : name) {
    if (ch == '/') ch = '.';
  }
  // toString() gives the message the exception's own getMessage() builds (some exceptions do not
  // store it in the Throwable field). The pending exception is set aside while Java code runs.
  Object* thrown = pending_;
  pending_ = nullptr;
  Object* text = nullptr;
  bool ok = callToString(thrown, text);
  if (ok && text) {
    char utf8[256];
    stringToUtf8(text, utf8, sizeof(utf8));
    pending_ = thrown;
    snprintf(buf, cap, "%s", utf8);
    return;
  }
  pending_ = thrown;
  Object* msg = pending_->fields()[0].ref;
  if (msg) {
    char msgText[160];
    stringToUtf8(msg, msgText, sizeof(msgText));
    snprintf(buf, cap, "%s: %s", name.c_str(), msgText);
  } else {
    snprintf(buf, cap, "%s", name.c_str());
  }
}

// ---------------------------------------------------------------------------
// Embedding entry point
// ---------------------------------------------------------------------------
inline bool VM::runStatic(const char* cls, const char* method) {
  if (invokeStatic(cls, method, "()V")) return true;
  // An uncaught exception is the program's own failure; a failed lookup (no class, no method) has only lastError().
  char text[256];
  if (hasException()) {
    describeException(text, sizeof(text));
    clearException();
  } else {
    snprintf(text, sizeof(text), "%s", lastError() ? lastError() : "cannot run the method");
  }
  emit(text, strlen(text));
  emit("\n", 1);
  return false;
}

inline bool VM::invokeStatic(const char* cls, const char* name, const char* desc,
                             const Slot* args, Slot* ret) {
  ClassInfo* c = findClass(cls);  // on failure its lastError() says why
  if (!c) return false;
  MethodInfo* m = findMethod(c, name, desc);
  if (!m) {
    setError("method not found: %s.%s%s", cls, name, desc);
    return false;
  }
  if (!initClass(c)) return false;
  Slot* base = stackTop_;
  if (base + m->argSlots + 1 > stackEnd_) {
    setError("VM stack exhausted calling %s.%s", cls, name);
    return false;
  }
  for (uint8_t i = 0; i < m->argSlots; i++) base[i] = args[i];
  if (!invokeMethod(m, base)) return false;
  if (ret) {
    for (uint8_t i = 0; i < m->retSlots; i++) ret[i] = base[i];
  }
  return true;
}

inline void VM::sleepMs(uint32_t ms) { delay_(ms); }

// ---------------------------------------------------------------------------
// Garbage collector roots
// ---------------------------------------------------------------------------
inline void VM::markRootsThunk(void* ctx, Heap& heap) {
  static_cast<VM*>(ctx)->markRoots(heap);
}

inline Object* VM::mirrorOf(ClassInfo* c) {
  if (c->mirror) return c->mirror;
  Object* m = newInstance(clsClass_);
  if (!m) return nullptr;
  longToSlots(static_cast<int64_t>(reinterpret_cast<intptr_t>(c)), m->fields());
  c->mirror = m;
  return m;
}

inline ClassInfo* VM::classOfMirror(Object* mirror) {
  return reinterpret_cast<ClassInfo*>(
      static_cast<intptr_t>(slotsToLong(mirror->fields())));
}

inline void VM::markRoots(Heap& h) {
  for (ClassInfo* c : classes_) h.markValue(c->mirror);
  for (ClassInfo* c : classes_) {
    for (size_t i = 0; i < c->staticRefMap.size(); i++) {
      if (c->staticRefMap[i]) h.markValue(c->statics[i].ref);
    }
  }
  for (Object* o : pinned_) h.markValue(o);
  for (Object* o : shutdownHooks_) h.markValue(o);
  for (Object* o : tempRoots_) h.markValue(o);
  h.markValue(pending_);
  h.markValue(oomError_);
  h.markConservative(stack_, stackTop_);
  // Every thread: its value stack, pending exception, java.lang.Thread and the locks it
  // holds or waits for. The running thread's frames and stack are the VM fields above.
  for (JavaThread* t : threads_) {
    h.markValue(t->threadObj);
    h.markValue(t->waitObj);
    if (t == current_) continue;
    h.markValue(t->pending);
    h.markConservative(t->stack, t->stackTop);
    for (const Frame& f : t->frames) h.markValue(f.monitor);
  }
  for (const Frame& f : frames_) h.markValue(f.monitor);
  for (const MonitorRecord& r : monitors_) h.markValue(r.obj);
}

}  // namespace TinyJVM
