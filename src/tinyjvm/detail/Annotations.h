// Annotation objects (java.lang.annotation). The annotations of a class, field, method or constructor
// are kept as they are written in the class file (ClassParser.h). When a program asks for one, the VM
// makes an object of a class generated for the annotation interface: each element method of the
// interface reads its value from the object's values array.
//
// This file is included by Builtins.h, inside namespace builtins (it uses primitiveMirror).
#pragma once

#include <map>

/**
 * The generated class of an annotation interface, and the element names in the order of its values.
 */
struct AnnotationClass {
  ClassInfo* iface = nullptr;
  ClassInfo* cls = nullptr;
  std::vector<std::string> names;  // element names
  std::vector<std::string> descs;  // element method descriptors
  uint32_t valuesSlot = 0;         // the slot of the values array in the generated object
};

/**
 * Keeps objects reachable while more are allocated: they live on the VM stack above the active frame,
 * which the collector scans. The destructor restores the stack top.
 */
class AnnotationRoots {
 public:
  explicit AnnotationRoots(VM& vm) : vm_(vm), saved_(vm.stackTop_) {}
  ~AnnotationRoots() { vm_.stackTop_ = saved_; }
  bool add(Object* o) {
    if (vm_.stackTop_ + 1 > vm_.stackEnd_) return false;
    vm_.stackTop_->ref = o;
    vm_.stackTop_++;
    return true;
  }

 private:
  VM& vm_;
  Slot* saved_;
};

// "Lpkg/Name;" -> "pkg/Name"; array and primitive descriptors are returned unchanged.
inline std::string annotationClassName(const std::string& desc) {
  if (desc.size() > 2 && desc[0] == 'L' && desc.back() == ';') return desc.substr(1, desc.size() - 2);
  return desc;
}

// The annotation method: returns the element named by the method (or the Annotation methods).
inline bool annotationDispatch(VM& vm, Slot* args, Slot* ret) {
  Object* self = args[0].ref;
  AnnotationClass* info = static_cast<AnnotationClass*>(self->cls->annotation);
  MethodInfo* m = vm.currentNative_;
  const std::string name = m->name;
  if (name == "annotationType") {
    ret[0].ref = vm.mirrorOf(info->iface);
    return true;
  }
  if (name == "equals") {
    ret[0].i = args[1].ref == self ? 1 : 0;
    return true;
  }
  if (name == "hashCode") {
    ret[0].i = 0;
    return true;
  }
  if (name == "toString") {
    std::string text = "@" + std::string(info->iface->name);
    for (char& ch : text) {
      if (ch == '/') ch = '.';
    }
    Object* s = vm.newString(text.c_str());
    if (!s) return false;
    ret[0].ref = s;
    return true;
  }
  int idx = -1;
  for (size_t i = 0; i < info->names.size(); i++) {
    if (info->names[i] == name) idx = static_cast<int>(i);
  }
  if (idx < 0) return vm.throwNew("java/lang/AbstractMethodError", name.c_str());
  Object* values = self->fields()[info->valuesSlot].ref;
  Object* boxed = reinterpret_cast<Object**>(values->data())[idx];
  char code = lambda_detail::returnCode(m->desc);
  if (code == 'L') {
    ret[0].ref = boxed;
    return true;
  }
  Slot src;
  src.ref = boxed;
  return lambda_detail::convertValue(vm, 'L', &src, code, ret);
}

// Frees the AnnotationClass of a generated class (called when its VM frees the class, see destroyClass).
inline void deleteAnnotationClass(void* info) { delete static_cast<AnnotationClass*>(info); }

// The generated class of an annotation interface (made once per interface and VM: it is a class of the VM,
// found by its name, and freed with it).
inline AnnotationClass* annotationClassFor(VM& vm, ClassInfo* iface) {
  std::string name = std::string(iface->name) + "$$Annotation";
  if (ClassInfo* made = vm.loadedClass(name.c_str())) return static_cast<AnnotationClass*>(made->annotation);

  AnnotationClass* info = new AnnotationClass();
  info->iface = iface;
  for (MethodInfo* m : iface->methods) {
    if ((m->flags & ACC_STATIC) || !(m->flags & ACC_ABSTRACT)) continue;
    info->names.push_back(m->name);
    info->descs.push_back(m->desc);  // the method descriptor
  }

  ClassInfo* c = vm.makeShell(name.c_str(), "java/lang/Object", ACC_PUBLIC | ACC_FINAL);
  c->interfaceNames.push_back(detail::copyCStr(iface->name));
  c->annotation = info;
  info->cls = c;

  FieldInfo* f = new FieldInfo();
  f->name = detail::copyCStr("values");
  f->desc = detail::copyCStr("[Ljava/lang/Object;");
  f->flags = ACC_PRIVATE | ACC_FINAL;
  f->owner = c;
  f->type = descriptorToType(f->desc[0]);
  f->width = 1;
  c->fields.push_back(f);

  auto addNative = [&](const char* mname, const char* mdesc) {
    MethodInfo* m = new MethodInfo();
    m->name = detail::copyCStr(mname);
    m->desc = detail::copyCStr(mdesc);
    m->flags = ACC_PUBLIC | ACC_NATIVE;
    m->owner = c;
    parseMethodDescriptor(m->desc, m->argSlots, m->retSlots, m->retType);
    m->maxLocals = static_cast<uint16_t>(m->argSlots + 1);
    m->native = annotationDispatch;
    c->methods.push_back(m);
  };
  for (size_t i = 0; i < info->names.size(); i++) addNative(info->names[i].c_str(), info->descs[i].c_str());
  addNative("annotationType", "()Ljava/lang/Class;");
  addNative("toString", "()Ljava/lang/String;");
  addNative("hashCode", "()I");
  addNative("equals", "(Ljava/lang/Object;)Z");

  vm.registerClass(c);
  if (!vm.linkClass(c)) {
    vm.throwMissingClass(c->name);
    return nullptr;
  }
  info->valuesSlot = c->fields[0]->slot;
  return info;
}

inline Object* annotationObject(VM& vm, const AnnotationData& data);

// The value of an element as an object (primitives are boxed), of the element type `desc`.
inline bool annotationElement(VM& vm, const ElementValue& ev, const std::string& desc, Slot& out) {
  out.ref = nullptr;
  // An array-typed element may be given as one value (JVMS 4.7.16.1): it is the array's only element.
  if (ev.tag != '[' && desc.size() > 1 && desc[0] == '[') {
    ElementValue one;
    one.tag = '[';
    one.items.push_back(ev);
    return annotationElement(vm, one, desc, out);
  }
  switch (ev.tag) {
    case 'B': case 'C': case 'I': case 'S': case 'Z': case 'J': case 'F': case 'D': {
      Slot src[2];
      memset(src, 0, sizeof(src));
      if (ev.tag == 'J' || ev.tag == 'D') {
        longToSlots(ev.num, src);
      } else if (ev.tag == 'F') {
        uint32_t bits = static_cast<uint32_t>(ev.num);
        memcpy(&src[0].f, &bits, sizeof(bits));
      } else {
        src[0].i = static_cast<int32_t>(ev.num);
      }
      return lambda_detail::convertValue(vm, ev.tag, src, 'L', &out);
    }
    case 's': {
      Object* s = vm.newString(ev.text.c_str());
      if (!s) return false;
      out.ref = s;
      return true;
    }
    case 'e': {
      ClassInfo* ec = vm.findClass(annotationClassName(ev.text).c_str());
      if (!ec || !vm.initClass(ec)) return false;
      Slot* constant = vm.staticField(ec->name, ev.constName.c_str());
      if (!constant) return vm.throwNew("java/lang/NoSuchFieldError", ev.constName.c_str());
      out.ref = constant->ref;
      return true;
    }
    case 'c': {
      if (ev.text.size() == 1) {  // a primitive or void class literal
        const char* names[] = {"void", "boolean", "char", "byte", "short", "int", "long", "float", "double"};
        const char codes[] = {'V', 'Z', 'C', 'B', 'S', 'I', 'J', 'F', 'D'};
        for (size_t i = 0; i < 9; i++) {
          if (ev.text[0] == codes[i]) {
            out.ref = primitiveMirror(vm, names[i]);
            return out.ref != nullptr;
          }
        }
        return false;
      }
      ClassInfo* k = vm.findClass(annotationClassName(ev.text).c_str());
      if (!k) return false;
      out.ref = vm.mirrorOf(k);
      return out.ref != nullptr;
    }
    case '@': {
      Object* a = annotationObject(vm, *ev.nested);
      out.ref = a;
      return a != nullptr;
    }
    case '[': {
      if (desc.size() < 2 || desc[0] != '[') return false;
      std::string elem = desc.substr(1);
      const std::vector<ElementValue>* items = &ev.items;
      uint32_t n = static_cast<uint32_t>(items->size());
      AnnotationRoots roots(vm);
      if (elem.size() == 1) {
        JType t = T_NONE;
        switch (elem[0]) {
          case 'Z': t = T_BOOLEAN; break;
          case 'C': t = T_CHAR; break;
          case 'F': t = T_FLOAT; break;
          case 'D': t = T_DOUBLE; break;
          case 'B': t = T_BYTE; break;
          case 'S': t = T_SHORT; break;
          case 'I': t = T_INT; break;
          case 'J': t = T_LONG; break;
          default: return false;
        }
        Object* arr = vm.allocArray(vm.primArray_[t], n);
        if (!arr) return false;
        out.ref = arr;
        for (uint32_t i = 0; i < n; i++) {
          const ElementValue& item = (*items)[i];
          uint8_t* base = arr->data();
          switch (t) {
            case T_BOOLEAN: case T_BYTE: base[i] = static_cast<uint8_t>(item.num); break;
            case T_CHAR: case T_SHORT:
              reinterpret_cast<uint16_t*>(base)[i] = static_cast<uint16_t>(item.num);
              break;
            case T_INT: case T_FLOAT:
              reinterpret_cast<uint32_t*>(base)[i] = static_cast<uint32_t>(item.num);
              break;
            default:
              reinterpret_cast<uint64_t*>(base)[i] = static_cast<uint64_t>(item.num);
              break;
          }
        }
        return true;
      }
      Object* arr = vm.allocArray(vm.arrayClassFor(desc.c_str()), n);
      if (!arr || !roots.add(arr)) return false;
      out.ref = arr;
      for (uint32_t i = 0; i < n; i++) {
        Slot v;
        if (!annotationElement(vm, (*items)[i], elem, v)) return false;
        reinterpret_cast<Object**>(arr->data())[i] = v.ref;
      }
      return true;
    }
    default:
      return false;
  }
}

// The annotation object for `data`. Elements without a value take their default.
inline Object* annotationObject(VM& vm, const AnnotationData& data) {
  ClassInfo* iface = vm.findClass(annotationClassName(data.type).c_str());
  if (!iface) return nullptr;
  AnnotationClass* info = annotationClassFor(vm, iface);
  if (!info || !vm.initClass(info->cls)) return nullptr;
  AnnotationRoots roots(vm);
  Object* obj = vm.newInstance(info->cls);
  if (!obj || !roots.add(obj)) return nullptr;
  Object* values = vm.allocArray(vm.arrayClassFor("[Ljava/lang/Object;"), static_cast<uint32_t>(info->names.size()));
  if (!values) return nullptr;
  obj->fields()[info->valuesSlot].ref = values;
  for (size_t i = 0; i < info->names.size(); i++) {
    const ElementValue* ev = nullptr;
    for (const auto& kv : data.values) {
      if (kv.first == info->names[i]) ev = &kv.second;
    }
    if (!ev) {
      for (MethodInfo* m : iface->methods) {
        if (strcmp(m->name, info->names[i].c_str()) == 0 && m->annotationDefault) ev = m->annotationDefault;
      }
    }
    Slot v;
    v.ref = nullptr;
    // The element's type is the return type of its method.
    std::string elemType = strchr(info->descs[i].c_str(), ')') + 1;
    if (ev && !annotationElement(vm, *ev, elemType, v)) return nullptr;
    reinterpret_cast<Object**>(values->data())[i] = v.ref;
  }
  return obj;
}

// The annotations of a reflection member: a class, a field, a method or a constructor.
inline const std::vector<AnnotationData>* annotationsOfClass(ClassInfo* c) {
  return c->annotations;
}
inline const std::vector<AnnotationData>* annotationsOfMember(VM& vm, Object* member) {
  FieldInfo* fClazz = vm.findField(member->cls, "clazz", "Ljava/lang/Class;");
  FieldInfo* fIndex = vm.findField(member->cls, "index", "I");
  if (!fClazz || !fIndex) return nullptr;
  ClassInfo* owner = vm.classOfMirror(member->fields()[fClazz->slot].ref);
  int32_t index = member->fields()[fIndex->slot].i;
  if (strcmp(member->cls->name, "java/lang/reflect/Field") == 0) {
    return index < static_cast<int32_t>(owner->fields.size()) ? owner->fields[index]->annotations : nullptr;
  }
  return index < static_cast<int32_t>(owner->methods.size()) ? owner->methods[index]->annotations : nullptr;
}

// The annotation of the list whose interface is `type` (null when there is none).
inline Object* annotationOfList(VM& vm, const std::vector<AnnotationData>* list, ClassInfo* type) {
  if (!list || !type) return nullptr;
  std::string desc = "L" + std::string(type->name) + ";";
  for (const AnnotationData& a : *list) {
    if (a.type == desc) return annotationObject(vm, a);
  }
  return nullptr;
}

// Class.getAnnotation(Class), Class.isAnnotationPresent(Class), Class.getAnnotations().
inline bool classAnnotation(VM& vm, Slot* args, Slot* ret) {
  ret[0].ref = nullptr;
  if (!args[1].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  Object* a = annotationOfList(vm, annotationsOfClass(vm.classOfMirror(args[0].ref)), vm.classOfMirror(args[1].ref));
  ret[0].ref = a;
  return true;
}
inline bool classIsAnnotationPresent(VM& vm, Slot* args, Slot* ret) {
  if (!args[1].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  ClassInfo* type = vm.classOfMirror(args[1].ref);
  std::string desc = "L" + std::string(type->name) + ";";
  const auto* list = annotationsOfClass(vm.classOfMirror(args[0].ref));
  ret[0].i = 0;
  if (list) {
    for (const AnnotationData& a : *list) {
      if (a.type == desc) ret[0].i = 1;
    }
  }
  return true;
}
// All the annotations of a list, as an Annotation[].
inline bool annotationArray(VM& vm, const std::vector<AnnotationData>* list, Slot* ret) {
  uint32_t n = list ? static_cast<uint32_t>(list->size()) : 0;
  AnnotationRoots roots(vm);
  Object* arr = vm.allocArray(vm.arrayClassFor("[Ljava/lang/annotation/Annotation;"), n);
  if (!arr || !roots.add(arr)) return false;
  for (uint32_t i = 0; i < n; i++) {
    Object* a = annotationObject(vm, (*list)[i]);
    if (!a) return false;
    reinterpret_cast<Object**>(arr->data())[i] = a;
  }
  ret[0].ref = arr;
  return true;
}
inline bool classAnnotations(VM& vm, Slot* args, Slot* ret) {
  return annotationArray(vm, annotationsOfClass(vm.classOfMirror(args[0].ref)), ret);
}
// AccessibleObject: annotation0(Class), annotations0() of a Field, Method or Constructor.
inline bool memberAnnotation(VM& vm, Slot* args, Slot* ret) {
  if (!args[1].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  ret[0].ref = nullptr;
  ret[0].ref = annotationOfList(vm, annotationsOfMember(vm, args[0].ref), vm.classOfMirror(args[1].ref));
  return true;
}
inline bool memberAnnotations(VM& vm, Slot* args, Slot* ret) {
  return annotationArray(vm, annotationsOfMember(vm, args[0].ref), ret);
}

// The number of parameters of a method descriptor.
inline size_t descriptorParameterCount(const char* desc) {
  size_t n = 0;
  const char* p = desc + 1;  // skip '('
  while (*p && *p != ')') {
    while (*p == '[') p++;
    if (*p == 'L') {
      while (*p && *p != ';') p++;
    }
    if (*p) p++;
    n++;
  }
  return n;
}
// Executable.getParameterAnnotations(): one Annotation[] per parameter.
inline bool memberParameterAnnotations(VM& vm, Slot* args, Slot* ret) {
  Object* member = args[0].ref;
  FieldInfo* fClazz = vm.findField(member->cls, "clazz", "Ljava/lang/Class;");
  FieldInfo* fIndex = vm.findField(member->cls, "index", "I");
  if (!fClazz || !fIndex) return vm.throwNew("java/lang/InternalError", "reflection class layout");
  ClassInfo* owner = vm.classOfMirror(member->fields()[fClazz->slot].ref);
  int32_t index = member->fields()[fIndex->slot].i;
  MethodInfo* m = index < static_cast<int32_t>(owner->methods.size()) ? owner->methods[index] : nullptr;
  if (!m) return vm.throwNew("java/lang/InternalError", "reflection member");
  size_t n = descriptorParameterCount(m->desc);
  AnnotationRoots roots(vm);
  Object* outer = vm.allocArray(vm.arrayClassFor("[[Ljava/lang/annotation/Annotation;"), static_cast<uint32_t>(n));
  if (!outer || !roots.add(outer)) return false;
  for (size_t i = 0; i < n; i++) {
    const std::vector<AnnotationData>* list =
        (m->paramAnnotations && i < m->paramAnnotations->size()) ? &(*m->paramAnnotations)[i] : nullptr;
    Slot inner;
    if (!annotationArray(vm, list, &inner)) return false;
    reinterpret_cast<Object**>(outer->data())[i] = inner.ref;
  }
  ret[0].ref = outer;
  return true;
}


// GenericTypes.memberSignature(member): the Signature attribute of a field, method or constructor, or null.
inline bool memberSignature(VM& vm, Slot* args, Slot* ret) {
  Object* member = args[0].ref;
  ret[0].ref = nullptr;
  FieldInfo* fClazz = vm.findField(member->cls, "clazz", "Ljava/lang/Class;");
  FieldInfo* fIndex = vm.findField(member->cls, "index", "I");
  if (!fClazz || !fIndex) return vm.throwNew("java/lang/InternalError", "reflection class layout");
  ClassInfo* owner = vm.classOfMirror(member->fields()[fClazz->slot].ref);
  int32_t index = member->fields()[fIndex->slot].i;
  const std::string* sig = nullptr;
  if (strcmp(member->cls->name, "java/lang/reflect/Field") == 0) {
    if (index < static_cast<int32_t>(owner->fields.size())) sig = owner->fields[index]->signature;
  } else if (index < static_cast<int32_t>(owner->methods.size())) {
    sig = owner->methods[index]->signature;
  }
  if (!sig) return true;
  Object* text = vm.newString(sig->c_str());
  if (!text) return false;
  ret[0].ref = text;
  return true;
}
