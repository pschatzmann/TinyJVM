// Core runtime data structures: slots, objects, classes, methods and fields.
#pragma once

#include <memory>
#include <string>
#include <utility>
#include <vector>

#include "Config.h"

namespace TinyJVM {

class VM;
struct Object;
struct ClassInfo;
struct MethodInfo;
struct FieldInfo;

/**
 * One operand-stack / local-variable slot. long and double occupy two slots
 * (low word first), exactly as in the JVM specification.
 */
union Slot {
  int32_t i;
  uint32_t u;
  float f;
  Object* ref;
};

// JVM primitive type codes (as used by newarray).
enum JType : uint8_t {
  T_NONE = 0,
  T_BOOLEAN = 4,
  T_CHAR = 5,
  T_FLOAT = 6,
  T_DOUBLE = 7,
  T_BYTE = 8,
  T_SHORT = 9,
  T_INT = 10,
  T_LONG = 11,
  T_REF = 12,
};

enum AccessFlags : uint16_t {
  ACC_PUBLIC = 0x0001,
  ACC_PRIVATE = 0x0002,
  ACC_PROTECTED = 0x0004,
  ACC_STATIC = 0x0008,
  ACC_FINAL = 0x0010,
  ACC_SYNCHRONIZED = 0x0020,
  ACC_NATIVE = 0x0100,
  ACC_INTERFACE = 0x0200,
  ACC_ABSTRACT = 0x0400,
};

enum ClassState : uint8_t {
  CS_LOADED = 0,
  CS_LINKED,
  CS_INITIALIZING,
  CS_INITIALIZED,
  CS_ERROR,
};

// Native method signature. args points at the first argument slot (receiver
// first for instance methods). The result, if any, is written to ret[0..1].
// Return false when an exception has been raised with VM::throwNew().
typedef bool (*NativeFn)(VM& vm, Slot* args, Slot* ret);

// ---------------------------------------------------------------------------
// Wide value helpers (long/double use two slots, low word first)
// ---------------------------------------------------------------------------
inline int64_t slotsToLong(const Slot* s) {
  uint64_t v = (static_cast<uint64_t>(s[1].u) << 32) | static_cast<uint64_t>(s[0].u);
  return static_cast<int64_t>(v);
}
inline void longToSlots(int64_t v, Slot* s) {
  uint64_t u = static_cast<uint64_t>(v);
  s[0].u = static_cast<uint32_t>(u);
  s[1].u = static_cast<uint32_t>(u >> 32);
}
inline double slotsToDouble(const Slot* s) {
  int64_t bits = slotsToLong(s);
  double d;
  memcpy(&d, &bits, sizeof(d));
  return d;
}
inline void doubleToSlots(double d, Slot* s) {
  int64_t bits;
  memcpy(&bits, &d, sizeof(bits));
  longToSlots(bits, s);
}

inline uint8_t elemSize(uint8_t t) {
  switch (t) {
    case T_BOOLEAN:
    case T_BYTE:
      return 1;
    case T_CHAR:
    case T_SHORT:
      return 2;
    case T_LONG:
    case T_DOUBLE:
      return 8;
    case T_REF:
      return sizeof(void*);
    default:
      return 4;
  }
}

// Maps the first character of a field descriptor to a JType.
inline uint8_t descriptorToType(char c) {
  switch (c) {
    case 'Z': return T_BOOLEAN;
    case 'C': return T_CHAR;
    case 'F': return T_FLOAT;
    case 'D': return T_DOUBLE;
    case 'B': return T_BYTE;
    case 'S': return T_SHORT;
    case 'I': return T_INT;
    case 'J': return T_LONG;
    case 'L':
    case '[': return T_REF;
    default: return T_NONE;
  }
}

// Computes the number of argument slots (receiver not included), the result
// slot count and the result type for a method descriptor such as "(IJ)V".
inline void parseMethodDescriptor(const char* desc, uint8_t& argSlots,
                                  uint8_t& retSlots, uint8_t& retType) {
  argSlots = 0;
  retSlots = 0;
  retType = T_NONE;
  if (desc[0] != '(') return;  // not a method descriptor (an empty one, from a bad class file)
  const char* p = desc + 1;  // skip '('
  while (*p && *p != ')') {
    char c = *p;
    if (c == 'J' || c == 'D') {
      argSlots += 2;
      p++;
    } else if (c == 'L') {
      while (*p && *p != ';') p++;
      if (*p) p++;
      argSlots += 1;
    } else if (c == '[') {
      while (*p == '[') p++;
      if (*p == 'L') {
        while (*p && *p != ';') p++;
      }
      if (*p) p++;
      argSlots += 1;
    } else {
      argSlots += 1;
      p++;
    }
  }
  if (*p == ')') p++;
  retType = descriptorToType(*p);
  if (*p == 'V') {
    retSlots = 0;
  } else if (retType == T_LONG || retType == T_DOUBLE) {
    retSlots = 2;
  } else {
    retSlots = 1;
  }
}

// ---------------------------------------------------------------------------
// Heap object header. Payload follows the header:
//   - instances: Slot[cls->instanceSlots]
//   - arrays:    elemSize(elemType) * length bytes
// ---------------------------------------------------------------------------
// Flags of arrays, kept in Object::pad. kArrayAccessed is set by data() and cleared by each
// eviction pass (the clock bit of large arrays); kArrayExternal marks a payload allocated apart
// from the header (large arrays, which can be swapped out).
constexpr uint8_t kArrayAccessed = 1;
constexpr uint8_t kArrayExternal = 2;

// Reads back the payload of a large array that was swapped out (set by the VM).
struct Object;
using ArrayFaultFn = uint8_t* (*)(void* ctx, Object*);
inline ArrayFaultFn& arrayFaultHook() {
  static ArrayFaultFn fn = nullptr;
  return fn;
}
inline void*& arrayFaultCtx() {
  static void* ctx = nullptr;
  return ctx;
}

/**
 * A Java object or array on the heap: its class, its monitor, and its fields or elements.
 */
struct Object {
  ClassInfo* cls;
  Object* gcNext;
  uint32_t length;  // array length (0 for instances)
  uint32_t size;    // total allocation size, used for heap accounting
  uint8_t isArray;
  uint8_t elemType;
  uint8_t marked;
  uint8_t pad;

  Slot* fields() { return reinterpret_cast<Slot*>(this + 1); }
  // Array elements. Ordinary arrays keep them right after the header. An external array (see
  // Heap::allocateExternal, used only when array swapping is enabled) stores a payload pointer
  // there instead; a null pointer means the payload is swapped out and is read back on access.
  uint8_t* rawData() { return *reinterpret_cast<uint8_t**>(this + 1); }
  uint8_t* data() {
    if (!(pad & kArrayExternal)) return reinterpret_cast<uint8_t*>(this + 1);
    pad |= kArrayAccessed;
    uint8_t* p = rawData();
    if (!p && length) p = arrayFaultHook()(arrayFaultCtx(), this);
    return p;
  }
};

/**
 * The resolution of a Methodref or InterfaceMethodref entry: the method, and the inline cache of the virtual
 * calls made through it (the receiver class last seen and its implementation). Made when the entry is first
 * resolved, so only the call sites that run have one.
 */
struct CallSite {
  MethodInfo* method;
  ClassInfo* cacheCls;
  MethodInfo* cacheM;
};

/**
 * Constant pool entry: 16 bytes. A class has one per constant (often thousands), so the payload is a union:
 * an entry uses only the member of its tag.
 *   Utf8 (1)                             str: the text (modified UTF-8, NUL terminated)
 *   Integer, Float, Long, Double         num: the bits (Integer and Float in the low 32)
 *   Class, String                        res: the ClassInfo*, or the interned String object
 *   Fieldref                             res: the FieldInfo*
 *   Methodref, InterfaceMethodref        res: the CallSite* (the method and the virtual call cache)
 *   InvokeDynamic                        res: the generated lambda class
 * res is null until the entry is resolved. Packed to 4 bytes, so that num needs no 8-byte alignment.
 */
#pragma pack(push, 4)
struct CpEntry {
  uint8_t tag;
  uint16_t a;  // first index operand (class, name, ...)
  uint16_t b;  // second index operand (name-and-type, ...)
  union {
    uint64_t num;
    char* str;
    void* res;
  };
};
#pragma pack(pop)
static_assert(sizeof(CpEntry) == 16, "a constant pool entry is 16 bytes");

/**
 * One entry of a method's exception table: the bytecode range it covers, its handler, and the type it catches.
 */
struct ExceptionEntry {
  uint16_t startPc, endPc, handlerPc, catchType;
};

// Annotations as written in a class file (RuntimeVisibleAnnotations, AnnotationDefault): the element
// values are kept as read, and turned into objects only when a program asks for them (detail/Annotations.h).
struct AnnotationData;
/**
 * The value of one annotation element: a constant, an enum, a class, a nested annotation or an array.
 */
struct ElementValue {
  uint8_t tag = 0;                              // B C D F I J S Z s e c @ [
  int64_t num = 0;                              // constants (float and double: their bits)
  std::string text;                             // s: the string; c: the class descriptor; e: the enum type
  std::string constName;                        // e: the constant's name
  std::vector<ElementValue> items;              // [: the elements
  std::shared_ptr<AnnotationData> nested;       // @: the annotation
};
/**
 * An annotation as read from a class file: its type and its element values.
 */
struct AnnotationData {
  std::string type;                             // descriptor of the annotation interface, e.g. "Lpkg/Ann;"
  std::vector<std::pair<std::string, ElementValue>> values;
};

/**
 * A method of a class: its name, descriptor and flags, and its bytecode or the native function bound to it.
 */
struct MethodInfo {
  char* name;
  char* desc;
  uint16_t flags;
  ClassInfo* owner;
  uint8_t argSlots;  // without receiver
  uint8_t retSlots;
  uint8_t retType;
  bool hasCode;
  uint16_t maxStack;
  uint16_t maxLocals;
  uint32_t codeLength;
  uint8_t* code;
  uint16_t excCount;
  ExceptionEntry* exc;
  NativeFn native;
  // A signature-polymorphic method of java.lang.invoke.MethodHandle (invoke, invokeExact): the call
  // site's descriptor is its own, see VM::invokePolymorphic.
  bool polymorphic = false;
  std::vector<AnnotationData>* annotations = nullptr;                  // RuntimeVisibleAnnotations
  std::vector<std::vector<AnnotationData>>* paramAnnotations = nullptr;  // per parameter
  ElementValue* annotationDefault = nullptr;                           // AnnotationDefault
  std::vector<std::pair<uint16_t, uint16_t>>* lines = nullptr;  // LineNumberTable: (pc, line)
  std::string* signature = nullptr;  // Signature (generic types), if any
};

/**
 * A field of a class: its name, its descriptor and flags, and its place in the instance or the static area.
 */
struct FieldInfo {
  char* name;
  char* desc;
  uint16_t flags;
  ClassInfo* owner;
  uint32_t slot;  // index into instance fields or the class statics array
  uint8_t width;  // 1 or 2 slots
  uint8_t type;   // JType
  bool hasConst;
  uint16_t constIdx;  // ConstantValue constant pool index
  uint64_t constBits;
  std::vector<AnnotationData>* annotations = nullptr;  // RuntimeVisibleAnnotations (if any)
  std::string* signature = nullptr;  // Signature (generic types), if any
};

/**
 * One entry of the BootstrapMethods attribute: the factory method handle (a
 * constant pool index) and its static arguments (constant pool indices).
 */
struct BootstrapMethod {
  uint16_t handle;
  std::vector<uint16_t> args;
};

/**
 * A loaded class: its name, its superclass and interfaces, its fields and methods, and its constant pool.
 */
struct ClassInfo {
  char* name;           // internal name, e.g. "java/lang/String" or "[I"
  char* superName;      // resolved lazily during linking
  std::vector<char*> interfaceNames;
  ClassInfo* super;
  std::vector<ClassInfo*> interfaces;
  uint16_t flags;
  uint8_t state;
  uint8_t arrayElem;    // non-zero when this is an array class (element JType)

  std::vector<CpEntry> cp;
  std::vector<FieldInfo*> fields;
  std::vector<MethodInfo*> methods;

  uint32_t instanceSlots;
  std::vector<uint8_t> refMap;  // per instance slot: 1 if it holds an Object*
  uint32_t staticSlots;
  std::vector<uint8_t> staticRefMap;
  Slot* statics;
  // Code swapping (see VM::setCodeBudget): bytes of bytecode held in RAM, the last use
  // (for least-recently-used eviction), and whether the code is on disk.
  uint32_t codeBytes = 0;
  uint32_t lastUse = 0;
  uint32_t swapId = 0;
  bool codeSwapped = false;
  Object* mirror;  // java.lang.Class instance for this class (GC root)
  std::vector<BootstrapMethod> bootstraps;  // for invokedynamic
  void* lambda;  // set for generated lambda classes: the LambdaInfo
  void* annotation = nullptr;  // set for generated annotation classes: the AnnotationClassInfo
  std::vector<AnnotationData>* annotations = nullptr;  // RuntimeVisibleAnnotations (if any)
  std::string* signature = nullptr;  // Signature (generic types), if any
  std::string* sourceFile = nullptr;  // SourceFile, if any
  // The access flags of this class as a member of its outer class (InnerClasses): static, private, ...
  uint16_t innerFlags = 0;
  bool hasInnerFlags = false;
};

}  // namespace TinyJVM
