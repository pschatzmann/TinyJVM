// invokedynamic support for lambdas and method references
// (java.lang.invoke.LambdaMetafactory, as emitted by javac for Java 8).
//
// For each lambda expression or method reference, the first execution of its
// invokedynamic site generates a small class that implements the functional
// interface. The captured values become fields of the lambda object. The
// interface method is a native that converts the arguments (boxing and
// unboxing included) and calls the implementation method. Non-capturing
// lambdas share one instance, as the JVM does.
//
// Not supported: altMetafactory bridges (rarely needed for javac's output),
// and StringConcatFactory (javac emits it only for targets >= 9).
#pragma once

#include <string>
#include <vector>

namespace TinyJVM {

/**
 * Describes one lambda class: how to call its implementation method.
 */
struct LambdaInfo {
  MethodInfo* target;            // implementation method (<init> for constructor refs)
  uint8_t refKind;               // MethodHandle kind (5 virtual, 6 static, 7 special, 8 new, 9 interface)
  ClassInfo* ctorClass;          // class to instantiate for constructor references (kind 8)
  std::vector<char> captured;    // types of the captured values (the lambda object's fields)
  std::vector<char> samParams;   // erased parameter types of the interface method
  char samReturn;                // erased return type of the interface method ('V' for void)
  std::vector<char> implParams;  // implementation parameter types, without the receiver
  char implReturn;               // implementation return type
  bool hasReceiver;              // the first value is the receiver of an instance method
  Object* singleton;             // shared instance of a non-capturing lambda (GC root)
};

namespace lambda_detail {

// Type code of a parameter or return type: 'L' for every reference type.
inline char typeCode(const char* p) { return (*p == 'L' || *p == '[') ? 'L' : *p; }

// Parameter type codes of a method descriptor, one entry per parameter.
inline std::vector<char> paramCodes(const char* desc) {
  std::vector<char> out;
  const char* p = desc + 1;  // skip '('
  while (*p && *p != ')') {
    if (*p == 'L') {
      while (*p && *p != ';') p++;
      if (*p) p++;
      out.push_back('L');
    } else if (*p == '[') {
      while (*p == '[') p++;
      if (*p == 'L') {
        while (*p && *p != ';') p++;
      }
      if (*p) p++;
      out.push_back('L');
    } else {
      out.push_back(*p);
      p++;
    }
  }
  return out;
}

inline char returnCode(const char* desc) {
  const char* p = strchr(desc, ')');
  return p ? typeCode(p + 1) : 'V';
}

inline int slotsOf(char code) { return (code == 'J' || code == 'D') ? 2 : (code == 'V' ? 0 : 1); }

/**
 * Box classes: the boxed type, its unboxing method and its valueOf factory.
 */
struct BoxInfo {
  char prim;
  const char* cls;
  const char* unboxName;
  const char* unboxDesc;
  const char* valueOfDesc;
};

inline const BoxInfo* boxFor(char prim) {
  static const BoxInfo kBoxes[] = {
      {'I', "java/lang/Integer", "intValue", "()I", "(I)Ljava/lang/Integer;"},
      {'J', "java/lang/Long", "longValue", "()J", "(J)Ljava/lang/Long;"},
      {'D', "java/lang/Double", "doubleValue", "()D", "(D)Ljava/lang/Double;"},
      {'F', "java/lang/Float", "floatValue", "()F", "(F)Ljava/lang/Float;"},
      {'Z', "java/lang/Boolean", "booleanValue", "()Z", "(Z)Ljava/lang/Boolean;"},
      {'C', "java/lang/Character", "charValue", "()C", "(C)Ljava/lang/Character;"},
      {'B', "java/lang/Byte", "byteValue", "()B", "(B)Ljava/lang/Byte;"},
      {'S', "java/lang/Short", "shortValue", "()S", "(S)Ljava/lang/Short;"},
  };
  for (const BoxInfo& b : kBoxes) {
    if (b.prim == prim) return &b;
  }
  return nullptr;
}

// Converts the value at `src` (type `from`) to type `to`, writing the result at
// `dst`. `dst` may alias `src` only if it is the same address. Boxing and
// unboxing call the box class methods, using `dst` as their argument area.
inline bool convertValue(VM& vm, char from, Slot* src, char to, Slot* dst) {
  if (from == 'V' || to == 'V') return true;
  bool fromRef = from == 'L', toRef = to == 'L';
  if (fromRef == toRef && (fromRef || from == to)) {
    if (!fromRef || true) {
      int n = slotsOf(from);
      if (n == 2) {
        dst[1] = src[1];
      }
      dst[0] = src[0];
    }
    return true;
  }
  // Boxing and unboxing call the box class in the free VM stack above the
  // live values (vm.stackTop_); `dst` may be a C++ buffer, so only the result is copied to it.
  if (!fromRef && toRef) {  // boxing
    const BoxInfo* box = boxFor(from);
    if (!box) return vm.throwNew("java/lang/InternalError", "cannot box this type");
    ClassInfo* c = vm.findClass(box->cls);
    if (!c) return false;
    MethodInfo* valueOf = vm.findDeclaredMethod(c, "valueOf", box->valueOfDesc);
    if (!valueOf) return vm.throwNew("java/lang/NoSuchMethodError", box->cls);
    if (!vm.initClass(c)) return false;
    Slot* base = vm.stackTop_;
    if (base + 8 > vm.stackEnd_) return vm.throwNew("java/lang/StackOverflowError", nullptr);
    base[0] = src[0];
    if (slotsOf(from) == 2) base[1] = src[1];
    if (!vm.invokeMethod(valueOf, base)) return false;
    dst[0] = base[0];
    return true;
  }
  if (fromRef && !toRef) {  // unboxing
    Object* boxed = src[0].ref;
    if (!boxed) return vm.throwNew("java/lang/NullPointerException", nullptr);
    const BoxInfo* box = boxFor(to);
    if (!box) return vm.throwNew("java/lang/InternalError", "cannot unbox to this type");
    MethodInfo* unbox = vm.findVirtual(boxed->cls, box->unboxName, box->unboxDesc);
    if (!unbox) return vm.throwNew("java/lang/ClassCastException", boxed->cls->name);
    Slot* base = vm.stackTop_;
    if (base + 8 > vm.stackEnd_) return vm.throwNew("java/lang/StackOverflowError", nullptr);
    base[0] = src[0];
    if (!vm.invokeMethod(unbox, base)) return false;
    dst[0] = base[0];
    if (slotsOf(to) == 2) dst[1] = base[1];
    return true;
  }
  // Primitive widening (the only primitive conversions javac's lambda adaptation needs).
  if (from == 'I' && to == 'J') { longToSlots(src[0].i, dst); return true; }
  if (from == 'I' && to == 'D') { doubleToSlots(src[0].i, dst); return true; }
  if (from == 'I' && to == 'F') { dst[0].f = static_cast<float>(src[0].i); return true; }
  if (from == 'J' && to == 'D') { doubleToSlots(static_cast<double>(slotsToLong(src)), dst); return true; }
  if (from == 'F' && to == 'D') { doubleToSlots(src[0].f, dst); return true; }
  if (from == to) {
    dst[0] = src[0];
    if (slotsOf(from) == 2) dst[1] = src[1];
    return true;
  }
  return vm.throwNew("java/lang/ClassCastException", "lambda argument conversion");
}

// The shared native behind every generated interface method.
inline bool lambdaDispatch(VM& vm, Slot* args, Slot* ret) {
  Object* self = args[0].ref;
  LambdaInfo* info = static_cast<LambdaInfo*>(self->cls->lambda);
  const bool isCtor = info->refKind == 8;

  // The values the implementation receives: the captured values (stored in the
  // lambda object), then the interface method's arguments.
  struct Value {
    char type;
    Slot s[2];
  };
  std::vector<Value> values;
  Slot* fields = self->fields();
  size_t k = 0;
  for (char c : info->captured) {
    Value v;
    v.type = c;
    v.s[0] = fields[k];
    if (slotsOf(c) == 2) v.s[1] = fields[k + 1];
    values.push_back(v);
    k += slotsOf(c);
  }
  size_t a = 1;  // args[0] is the lambda object
  for (char c : info->samParams) {
    Value v;
    v.type = c;
    v.s[0] = args[a];
    if (slotsOf(c) == 2) v.s[1] = args[a + 1];
    values.push_back(v);
    a += slotsOf(c);
  }

  // Parameter types of the implementation call. A constructor reference
  // takes its parameters directly; the new object is added in front.
  std::vector<char> targets;
  if (info->hasReceiver) targets.push_back('L');
  for (char c : info->implParams) targets.push_back(c);
  if (isCtor) targets = info->implParams;
  if (values.size() != targets.size()) {
    return vm.throwNew("java/lang/InternalError", "lambda argument count mismatch");
  }

  // Build the implementation arguments in the free stack above the caller.
  // Converted values are kept below stackTop_, so they stay reachable while boxing allocates.
  Slot* scratch = vm.stackTop_;
  size_t need = isCtor ? 1 : 0;
  for (char c : targets) need += static_cast<size_t>(slotsOf(c));
  if (scratch + need + 16 > vm.stackEnd_) return vm.throwNew("java/lang/StackOverflowError", nullptr);
  memset(scratch, 0, (need + 16) * sizeof(Slot));
  Slot* dst = scratch;
  Object* created = nullptr;
  if (isCtor) {
    if (!vm.initClass(info->ctorClass)) return false;
    created = vm.newInstance(info->ctorClass);
    if (!created) return false;
    dst[0].ref = created;
    dst += 1;
  }
  for (size_t i = 0; i < values.size(); i++) {
    int w = slotsOf(targets[i]);
    vm.stackTop_ = dst + (w > 0 ? w : 1);
    if (!convertValue(vm, values[i].type, values[i].s, targets[i], dst)) {
      vm.stackTop_ = scratch;
      return false;
    }
    dst += w;
  }
  vm.stackTop_ = scratch + need;

  // Invoke the implementation.
  MethodInfo* target = info->target;
  bool ok;
  if (isCtor) {
    ok = vm.invokeMethod(target, scratch);
  } else if (info->refKind == 5 || info->refKind == 9) {
    Object* recv = scratch[0].ref;
    if (!recv) {
      vm.stackTop_ = scratch;
      return vm.throwNew("java/lang/NullPointerException", nullptr);
    }
    MethodInfo* m = vm.findVirtual(recv->cls, target->name, target->desc);
    if (!m) {
      vm.stackTop_ = scratch;
      return vm.throwNew("java/lang/AbstractMethodError", target->name);
    }
    ok = vm.invokeMethod(m, scratch);
  } else {
    ok = vm.invokeMethod(target, scratch);
  }
  if (!ok) {
    vm.stackTop_ = scratch;
    return false;
  }

  // Convert the result to the interface method's return type.
  if (info->samReturn != 'V') {
    Slot out[2];
    memset(out, 0, sizeof(out));
    char produced = info->implReturn;
    if (isCtor) {
      out[0].ref = created;
      produced = 'L';
    } else {
      out[0] = scratch[0];
      out[1] = scratch[1];
    }
    vm.stackTop_ = scratch + need;
    if (!convertValue(vm, produced, out, info->samReturn, ret)) {
      vm.stackTop_ = scratch;
      return false;
    }
  }
  vm.stackTop_ = scratch;
  return true;
}

}  // namespace lambda_detail

// The class of a lambda or method reference implementing `ifaceName`: its interface method calls
// `target` (with refKind as in the MethodHandle kinds). `siteDesc` gives the captured values. Returns
// nullptr with an exception pending on error.
inline ClassInfo* VM::lambdaClassFor(const char* ownerName, const std::string& ifaceName, const char* samName,
                                     const char* samDesc, const char* siteDesc, MethodInfo* target, uint8_t refKind,
                                     ClassInfo* ctorClass) {
  using namespace lambda_detail;
  if (!findClass(ifaceName.c_str())) {
    throwNew("java/lang/NoClassDefFoundError", ifaceName.c_str());
    return nullptr;
  }
  LambdaInfo* info = new LambdaInfo();
  info->target = target;
  info->refKind = refKind;
  info->ctorClass = ctorClass;
  info->captured = paramCodes(siteDesc);
  info->samParams = paramCodes(samDesc);
  info->samReturn = returnCode(samDesc);
  info->implParams = paramCodes(target->desc);
  info->implReturn = returnCode(target->desc);
  info->hasReceiver = refKind == 5 || refKind == 7 || refKind == 9;
  info->singleton = nullptr;
  // The generated class: one field per captured value, and the interface method.
  static int counter = 0;
  std::string name = std::string(ownerName) + "$$Lambda$" + std::to_string(++counter);
  ClassInfo* c = makeShell(name.c_str(), "java/lang/Object", ACC_PUBLIC | ACC_FINAL);
  c->interfaceNames.push_back(copyCStr(ifaceName.c_str()));
  c->lambda = info;
  for (size_t i = 0; i < info->captured.size(); i++) {
    char code = info->captured[i];
    FieldInfo* f = new FieldInfo();
    memset(f, 0, sizeof(FieldInfo));
    std::string fname = "arg" + std::to_string(i);
    f->name = copyCStr(fname.c_str());
    std::string fdesc = code == 'L' ? std::string("Ljava/lang/Object;") : std::string(1, code);
    f->desc = copyCStr(fdesc.c_str());
    f->flags = ACC_PRIVATE | ACC_FINAL;
    f->owner = c;
    f->type = descriptorToType(f->desc[0]);
    f->width = (f->type == T_LONG || f->type == T_DOUBLE) ? 2 : 1;
    c->fields.push_back(f);
  }
  MethodInfo* m = new MethodInfo();
  memset(m, 0, sizeof(MethodInfo));
  m->name = copyCStr(samName);
  m->desc = copyCStr(samDesc);
  m->flags = ACC_PUBLIC | ACC_NATIVE;
  m->owner = c;
  parseMethodDescriptor(m->desc, m->argSlots, m->retSlots, m->retType);
  m->maxLocals = static_cast<uint16_t>(m->argSlots + 1);
  m->native = lambdaDispatch;
  c->methods.push_back(m);

  registerClass(c);
  if (!linkClass(c)) {
    throwMissingClass(c->name);
    return nullptr;
  }
  return c;
}

// Creates (once per invokedynamic site) the class and the call information of a
// lambda or method reference. Returns nullptr with an exception pending on error.
inline ClassInfo* VM::lambdaSite(ClassInfo* owner, uint16_t indyIdx) {
  using namespace lambda_detail;
  CpEntry& site = owner->cp[indyIdx];
  if (site.res) return static_cast<ClassInfo*>(site.res);

  if (site.a >= owner->bootstraps.size()) {
    throwNew("java/lang/BootstrapMethodError", "bad bootstrap method index");
    return nullptr;
  }
  const BootstrapMethod& bsm = owner->bootstraps[site.a];
  const CpEntry& handle = owner->cp[bsm.handle];
  const CpEntry& factoryRef = owner->cp[handle.b];
  const char* factoryClass = owner->cp[owner->cp[factoryRef.a].a].str;
  if (strcmp(factoryClass, "java/lang/invoke/LambdaMetafactory") != 0 || bsm.args.size() < 3) {
    std::string what = std::string("invokedynamic bootstrap ") + factoryClass;
    throwNew("java/lang/UnsupportedOperationException", what.c_str());
    return nullptr;
  }

  // Bootstrap arguments: erased interface method type, implementation handle, instantiated type.
  const char* samDesc = owner->cp[owner->cp[bsm.args[0]].a].str;
  const CpEntry& implHandle = owner->cp[bsm.args[1]];
  uint8_t refKind = static_cast<uint8_t>(implHandle.a);
  MethodInfo* target = resolveMethodRef(owner, implHandle.b);
  if (!target) return nullptr;

  // The invokedynamic name and descriptor: the interface method name, and the captured types.
  const CpEntry& nt = owner->cp[site.b];
  const char* samName = owner->cp[nt.a].str;
  const char* siteDesc = owner->cp[nt.b].str;
  const char* ret = strchr(siteDesc, ')');
  std::string ifaceName(ret + 2, strlen(ret + 2) - 1);  // "Lpkg/Iface;" without the ';'
  ClassInfo* ctorCls = refKind == 8 ? resolveClassRef(owner, owner->cp[implHandle.b].a) : nullptr;
  if (refKind == 8 && !ctorCls) return nullptr;
  ClassInfo* c = lambdaClassFor(owner->name, ifaceName, samName, samDesc, siteDesc, target, refKind, ctorCls);
  if (!c) return nullptr;
  site.res = c;
  return c;
}

// StringConcatFactory.makeConcatWithConstants: the site concatenates its arguments as the recipe says (\1 is the
// next argument, \2 the next constant of the bootstrap arguments).
inline bool VM::isConcatSite(ClassInfo* owner, uint16_t indyIdx) const {
  const CpEntry& site = owner->cp[indyIdx];
  if (site.a >= owner->bootstraps.size()) return false;
  const BootstrapMethod& bsm = owner->bootstraps[site.a];
  const CpEntry& handle = owner->cp[bsm.handle];
  const CpEntry& factoryRef = owner->cp[handle.b];
  const CpEntry& nt = owner->cp[factoryRef.b];
  return strcmp(owner->cp[owner->cp[factoryRef.a].a].str, "java/lang/invoke/StringConcatFactory") == 0 &&
         strcmp(owner->cp[nt.a].str, "makeConcatWithConstants") == 0;
}

// The text of an argument of type `code` (String.valueOf semantics), as a C++ string. Returns false with an
// exception pending on failure.
inline bool concatArgText(VM& vm, char code, Slot* v, std::string& out) {
  if (code == 'L') {
    if (!v->ref) {
      out += "null";
      return true;
    }
    Object* s = nullptr;
    if (!vm.callToString(v->ref, s)) return false;
    char buf[1024];
    size_t n = vm.stringToUtf8(s, buf, sizeof(buf));
    out.append(buf, n);
    return true;
  }
  char tmp[48];
  switch (code) {
    case 'Z': out += v->i ? "true" : "false"; return true;
    case 'C': {
      uint16_t unit = static_cast<uint16_t>(v->i);
      Object* one = vm.newStringUtf16(&unit, 1);
      if (!one) return false;
      char buf[16];
      size_t n = vm.stringToUtf8(one, buf, sizeof(buf));
      out.append(buf, n);
      return true;
    }
    case 'J': snprintf(tmp, sizeof(tmp), "%lld", static_cast<long long>(slotsToLong(v))); out += tmp; return true;
    case 'F': {
      // Float.toString through the library (the shortest representation, as the JDK prints it).
      Slot a[1];
      a[0] = *v;
      Slot r[1];
      if (!vm.invokeStatic("java/lang/Float", "toString", "(F)Ljava/lang/String;", a, r)) return false;
      char buf[64];
      size_t n = vm.stringToUtf8(r[0].ref, buf, sizeof(buf));
      out.append(buf, n);
      return true;
    }
    case 'D': {
      Slot a[2];
      a[0] = v[0];
      a[1] = v[1];
      Slot r[1];
      if (!vm.invokeStatic("java/lang/Double", "toString", "(D)Ljava/lang/String;", a, r)) return false;
      char buf[64];
      size_t n = vm.stringToUtf8(r[0].ref, buf, sizeof(buf));
      out.append(buf, n);
      return true;
    }
    default:
      snprintf(tmp, sizeof(tmp), "%d", static_cast<int>(v->i));
      out += tmp;
      return true;
  }
}

// The string of a concatenation site, from its argument slots `base` (nt: the site's name and descriptor).
inline Object* VM::concatSite(ClassInfo* owner, uint16_t indyIdx, Slot* base, const CpEntry& nt) {
  using namespace lambda_detail;
  VM& vm = *this;
  const CpEntry& site = owner->cp[indyIdx];
  const BootstrapMethod& bsm = owner->bootstraps[site.a];
  if (bsm.args.empty()) return nullptr;
  const char* recipe = owner->cp[owner->cp[bsm.args[0]].a].str;
  std::vector<char> codes = paramCodes(owner->cp[nt.b].str);
  std::vector<Slot*> at;
  Slot* v = base;
  for (char c : codes) {
    at.push_back(v);
    v += slotsOf(c);
  }
  std::string out;
  size_t argIdx = 0;
  size_t constIdx = 1;
  for (const char* p = recipe; *p; p++) {
    if (*p == '\1') {
      if (argIdx >= codes.size() || !concatArgText(vm, codes[argIdx], at[argIdx], out)) return nullptr;
      argIdx++;
    } else if (*p == '\2') {
      // A constant of the bootstrap arguments: a String, or a number (written as its decimal form).
      if (constIdx < bsm.args.size()) {
        const CpEntry& k = owner->cp[bsm.args[constIdx]];
        if (k.tag == 8) {
          out += owner->cp[k.a].str;
        } else {
          char tmp[32];
          snprintf(tmp, sizeof(tmp), "%lld", static_cast<long long>(static_cast<int64_t>(k.num)));
          out += tmp;
        }
      }
      constIdx++;
    } else {
      out += *p;
    }
  }
  return vm.newString(out.c_str());
}

// Evaluates an invokedynamic site: returns a lambda object holding the captured
// values (args points at them, in declaration order).
inline Object* VM::newLambda(ClassInfo* owner, uint16_t indyIdx, Slot* captured, uint32_t capturedSlots) {
  ClassInfo* c = lambdaSite(owner, indyIdx);
  if (!c) return nullptr;
  return newLambdaObject(c, captured, capturedSlots);
}

// A lambda object of the class `c` holding the captured values.
inline Object* VM::newLambdaObject(ClassInfo* c, Slot* captured, uint32_t capturedSlots) {
  LambdaInfo* info = static_cast<LambdaInfo*>(c->lambda);
  if (info->captured.empty()) {
    if (!info->singleton) {
      info->singleton = newInstance(c);
      if (!info->singleton) return nullptr;
      pinned_.push_back(info->singleton);
    }
    return info->singleton;
  }
  Object* obj = newInstance(c);
  if (!obj) return nullptr;
  memcpy(obj->fields(), captured, capturedSlots * sizeof(Slot));
  return obj;
}

}  // namespace TinyJVM
