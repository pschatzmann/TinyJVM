// Method handles (java.lang.invoke) and the signature-polymorphic call.
//
// A MethodHandle object keeps a pointer to a MethodHandleTarget (its `target` field, a long) and the
// leading arguments bound with bindTo (its `bound` array). The targets are created by the VM for the
// reflective lookups of MethodHandles.Lookup and for LambdaMetafactory, which generates a lambda class
// (see Lambda.h) for each factory.
//
// MethodHandle.invoke and invokeExact are signature polymorphic: a call site gives its own descriptor,
// and the VM passes the bound values and then the call site's arguments to the target as they are. No
// conversions (boxing, widening) are applied, so the call site must match the target's types exactly.
#pragma once

#include <map>
#include <utility>

namespace TinyJVM {

enum MethodHandleKind : uint8_t {
  MhStatic = 0,       // a static method: its arguments are the handle's
  MhVirtual = 1,      // an instance method: the receiver is the first argument
  MhConstructor = 2,  // a constructor: creates the object and returns it
  MhLambda = 3,       // a lambda factory: returns a new object of a generated class
};

/**
 * What a method handle calls: a method, a constructor or a field, with the kind of call it makes.
 */
struct MethodHandleTarget {
  uint8_t kind;
  MethodInfo* method;  // static, virtual and constructor targets (<init> for constructors)
  ClassInfo* cls;      // constructor: the class to instantiate; lambda: the generated class
};

// The target record of a kind, shared by all handles of the same method. The records belong to the VM
// (VM::mhTargets_, freed with it), because they point to its methods and classes. Null when out of memory.
inline MethodHandleTarget* methodHandleTarget(VM& vm, uint8_t kind, MethodInfo* m, ClassInfo* c) {
  for (void* p : vm.mhTargets_) {
    MethodHandleTarget* t = static_cast<MethodHandleTarget*>(p);
    if (t->kind == kind && t->method == m && t->cls == c) return t;
  }
  MethodHandleTarget* t = static_cast<MethodHandleTarget*>(malloc(sizeof(MethodHandleTarget)));
  if (!t) return nullptr;
  t->kind = kind;
  t->method = m;
  t->cls = c;
  vm.mhTargets_.push_back(t);
  return t;
}

// The reference of a signature-polymorphic call: a copy of the declared method (invoke or invokeExact,
// with the generic descriptor) that takes the call site's descriptor.
inline MethodInfo* VM::polymorphicRef(ClassInfo* c, const char* name, const char* desc) {
  MethodInfo* declared = findMethod(c, name, "([Ljava/lang/Object;)Ljava/lang/Object;");
  if (!declared) return nullptr;
  MethodInfo* m = new MethodInfo(*declared);
  m->desc = copyCStr(desc);
  // The copy owns only its descriptor: the attributes stay with the declared method (see freeClass).
  m->annotations = nullptr;
  m->paramAnnotations = nullptr;
  m->annotationDefault = nullptr;
  m->lines = nullptr;
  m->signature = nullptr;
  polymorphicRefs_.push_back(m);
  parseMethodDescriptor(m->desc, m->argSlots, m->retSlots, m->retType);
  m->native = nullptr;
  m->polymorphic = true;
  return m;
}

// Calls the handle at base[0] with the call site's arguments (base[1..]). The result is written at
// base[0..ref->retSlots).
inline bool VM::invokePolymorphic(MethodInfo* ref, Slot* base) {
  Object* h = base[0].ref;
  if (!h) return throwNew("java/lang/NullPointerException", nullptr);
  ClassInfo* mh = loadedClass("java/lang/invoke/MethodHandle");
  FieldInfo* targetField = mh ? findField(mh, "target", "J") : nullptr;
  FieldInfo* boundField = mh ? findField(mh, "bound", "[Ljava/lang/Object;") : nullptr;
  if (!targetField || !boundField) return throwNew("java/lang/InternalError", "MethodHandle fields");
  MethodHandleTarget* t = reinterpret_cast<MethodHandleTarget*>(
      static_cast<intptr_t>(slotsToLong(h->fields() + targetField->slot)));
  Object* boundArr = h->fields()[boundField->slot].ref;
  uint32_t nb = boundArr ? boundArr->length : 0;
  uint32_t argSlots = ref->argSlots;
  uint32_t count = nb + argSlots;

  // The arguments go to the free stack above the frame: a collection during the call sees them.
  Slot* old = stackTop_;
  Slot* scratch = old;
  if (scratch + count + 4 > stackEnd_) return throwNew("java/lang/StackOverflowError", nullptr);
  Object** elems = boundArr ? reinterpret_cast<Object**>(boundArr->data()) : nullptr;
  for (uint32_t i = 0; i < nb; i++) scratch[i].ref = elems[i];
  memmove(scratch + nb, base + 1, argSlots * sizeof(Slot));
  stackTop_ = scratch + count;

  auto fail = [&](const char* cls, const char* what) {
    stackTop_ = old;
    return throwNew(cls, what);
  };
  if (!t) return fail("java/lang/InternalError", "method handle without a target");

  Slot result[2];
  memset(result, 0, sizeof(result));
  bool ok = false;
  switch (t->kind) {
    case MhStatic: {
      MethodInfo* m = t->method;
      if (count != m->argSlots) return fail("java/lang/invoke/WrongMethodTypeException", m->name);
      if (m->owner->state != CS_INITIALIZED && !initClass(m->owner)) {
        stackTop_ = old;
        return false;
      }
      ok = invokeMethod(m, scratch);
      result[0] = scratch[0];
      result[1] = scratch[1];
      break;
    }
    case MhVirtual: {
      MethodInfo* m = t->method;
      if (count != m->argSlots + 1) return fail("java/lang/invoke/WrongMethodTypeException", m->name);
      Object* recv = scratch[0].ref;
      if (!recv) return fail("java/lang/NullPointerException", nullptr);
      MethodInfo* target = findVirtual(recv->cls, m->name, m->desc);
      if (!target) return fail("java/lang/AbstractMethodError", m->name);
      ok = invokeMethod(target, scratch);
      result[0] = scratch[0];
      result[1] = scratch[1];
      break;
    }
    case MhConstructor: {
      MethodInfo* m = t->method;
      if (count != m->argSlots) return fail("java/lang/invoke/WrongMethodTypeException", "<init>");
      if (t->cls->state != CS_INITIALIZED && !initClass(t->cls)) {
        stackTop_ = old;
        return false;
      }
      // scratch[0] keeps the new object for the result; scratch[1] is the receiver of the constructor.
      memmove(scratch + 2, scratch, count * sizeof(Slot));
      scratch[0].ref = nullptr;
      scratch[1].ref = nullptr;
      stackTop_ = scratch + count + 2;
      Object* obj = newInstance(t->cls);
      if (!obj) {
        stackTop_ = old;
        return false;
      }
      scratch[0].ref = obj;
      scratch[1].ref = obj;
      ok = invokeMethod(m, scratch + 1);
      result[0].ref = obj;
      break;
    }
    case MhLambda: {
      Object* obj = newLambdaObject(t->cls, scratch, count);
      ok = obj != nullptr;
      result[0].ref = obj;
      break;
    }
    default:
      return fail("java/lang/InternalError", "unknown method handle kind");
  }
  stackTop_ = old;
  if (!ok) return false;
  if (ref->retSlots >= 1) base[0] = result[0];
  if (ref->retSlots == 2) base[1] = result[1];
  return true;
}

}  // namespace TinyJVM
