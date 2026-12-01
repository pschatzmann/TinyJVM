// Built-in classes implemented in C++: a small subset of java.lang / java.io.
//
//   java.lang.Object, String, StringBuilder, System, Math, Thread, Runnable,
//   java.io.PrintStream, and the usual exception hierarchy.
//
// Layout conventions the runtime relies on:
//   java/lang/String         field 0: value ([C)
//   java/lang/Throwable      field 0: message (String), used by VM::throwNew
#pragma once

#include <map>

#include "VM.h"

#ifdef TJVM_WITH_TZDB
#include "TzdbData.h"
#endif

// BSD sockets: POSIX hosts and the ESP32 (lwIP) both provide this API.
#if defined(__unix__) || defined(__APPLE__) || defined(ESP32) || defined(ESP_PLATFORM)
#define TJVM_HAS_SOCKETS 1
#include <arpa/inet.h>
#include <netdb.h>
#include <netinet/in.h>
#include <sys/select.h>
#include <sys/socket.h>
#include <sys/types.h>
#include <unistd.h>
#endif

// The network backend of the socket natives (BSD sockets, or the Arduino network classes).
#include "net/NetBackend.h"

#if defined(ESP_PLATFORM) || defined(ESP32)
#include <esp_random.h>
#endif

namespace TinyJVM {

// ---------------------------------------------------------------------------
// ClassBuilder
// ---------------------------------------------------------------------------
inline ClassBuilder::ClassBuilder(VM& vm, const char* name, const char* superName, uint16_t flags)
    : vm_(vm), c_(vm.makeShell(name, superName, flags)) {}

inline ClassBuilder& ClassBuilder::implements(const char* interfaceName) {
  c_->interfaceNames.push_back(copyCStr(interfaceName));
  return *this;
}

inline ClassBuilder& ClassBuilder::field(const char* name, const char* desc, bool isStatic) {
  FieldInfo* f = new FieldInfo();
  memset(f, 0, sizeof(FieldInfo));
  f->name = copyCStr(name);
  f->desc = copyCStr(desc);
  f->flags = static_cast<uint16_t>(ACC_PUBLIC | (isStatic ? ACC_STATIC : 0));
  f->owner = c_;
  f->type = descriptorToType(desc[0]);
  f->width = (f->type == T_LONG || f->type == T_DOUBLE) ? 2 : 1;
  c_->fields.push_back(f);
  return *this;
}

inline void ClassBuilder::addMethod(const char* name, const char* desc, NativeFn fn,
                                    uint16_t flags) {
  MethodInfo* m = new MethodInfo();
  memset(m, 0, sizeof(MethodInfo));
  m->name = copyCStr(name);
  m->desc = copyCStr(desc);
  m->flags = flags;
  m->owner = c_;
  parseMethodDescriptor(desc, m->argSlots, m->retSlots, m->retType);
  m->maxLocals = static_cast<uint16_t>(m->argSlots + ((flags & ACC_STATIC) ? 0 : 1));
  m->native = fn;
  c_->methods.push_back(m);
}

inline ClassBuilder& ClassBuilder::method(const char* name, const char* desc, NativeFn fn,
                                          bool isStatic) {
  addMethod(name, desc, fn,
            static_cast<uint16_t>(ACC_PUBLIC | ACC_NATIVE | (isStatic ? ACC_STATIC : 0)));
  return *this;
}

inline ClassBuilder& ClassBuilder::abstractMethod(const char* name, const char* desc) {
  addMethod(name, desc, nullptr, static_cast<uint16_t>(ACC_PUBLIC | ACC_ABSTRACT));
  return *this;
}

inline ClassInfo* ClassBuilder::done() {
  vm_.registerClass(c_);
  return vm_.linkClass(c_) ? c_ : nullptr;
}

namespace builtins {

// ---- helpers ----------------------------------------------------------------
inline Object* charsOf(Object* str) { return str->fields()[0].ref; }

inline void appendUnits(VM& vm, Object* sb, const uint16_t* src, uint32_t n);

inline void appendAscii(VM& vm, Object* sb, const char* text) {
  uint16_t buf[64];
  uint32_t n = 0;
  for (const char* p = text; *p && n < 64; p++) buf[n++] = static_cast<uint8_t>(*p);
  appendUnits(vm, sb, buf, n);
}

// Formats a Java-like floating point value ("1.0", "NaN", "Infinity").
inline void formatFloating(double v, bool isFloat, char* buf, size_t cap) {
  if (v != v) {
    snprintf(buf, cap, "NaN");
    return;
  }
  if (v == INFINITY || v == -INFINITY) {
    snprintf(buf, cap, "%sInfinity", v < 0 ? "-" : "");
    return;
  }
  snprintf(buf, cap, isFloat ? "%.7g" : "%.15g", v);
  if (!strchr(buf, '.') && !strchr(buf, 'e')) strcat(buf, ".0");
}

// Appends UTF-16 units to a StringBuilder, growing its char[] when needed.
inline void appendUnits(VM& vm, Object* sb, const uint16_t* src, uint32_t n) {
  Object* arr = sb->fields()[0].ref;
  uint32_t count = static_cast<uint32_t>(sb->fields()[1].i);
  if (count + n > arr->length) {
    uint32_t cap = arr->length * 2;
    if (cap < count + n) cap = count + n;
    Object* grown = vm.allocArray(vm.primArray_[T_CHAR], cap);
    if (!grown) return;  // OutOfMemoryError is pending
    memcpy(grown->data(), arr->data(), count * sizeof(uint16_t));
    sb->fields()[0].ref = grown;
    arr = grown;
  }
  memcpy(reinterpret_cast<uint16_t*>(arr->data()) + count, src, n * sizeof(uint16_t));
  sb->fields()[1].i = static_cast<int32_t>(count + n);
}

// Writes a String (or "null") to the output in small UTF-8 chunks.
inline void emitString(VM& vm, Object* str) {
  if (!str) {
    vm.emit("null", 4);
    return;
  }
  Object* arr = charsOf(str);
  if (!arr) return;
  const uint16_t* units = reinterpret_cast<const uint16_t*>(arr->data());
  char out[64];
  size_t n = 0;
  for (uint32_t i = 0; i < arr->length; i++) {
    uint32_t c = units[i];
    if (n + 4 > sizeof(out)) {
      vm.emit(out, n);
      n = 0;
    }
    if (c < 0x80) {
      out[n++] = static_cast<char>(c);
    } else if (c < 0x800) {
      out[n++] = static_cast<char>(0xC0 | (c >> 6));
      out[n++] = static_cast<char>(0x80 | (c & 0x3F));
    } else {
      out[n++] = static_cast<char>(0xE0 | (c >> 12));
      out[n++] = static_cast<char>(0x80 | ((c >> 6) & 0x3F));
      out[n++] = static_cast<char>(0x80 | (c & 0x3F));
    }
  }
  if (n) vm.emit(out, n);
}

// ---- java.lang.Object -------------------------------------------------------
inline bool objInit(VM&, Slot*, Slot*) { return true; }
inline bool objHashCode(VM&, Slot* args, Slot* ret) {
  uintptr_t addr = reinterpret_cast<uintptr_t>(args[0].ref);
  ret[0].i = static_cast<int32_t>(addr >> 4);
  return true;
}
// System.identityHashCode: the same address-based hash as Object.hashCode
// (the heap does not move objects), and 0 for null.
inline bool sysIdentityHashCode(VM&, Slot* args, Slot* ret) {
  uintptr_t addr = reinterpret_cast<uintptr_t>(args[0].ref);
  ret[0].i = args[0].ref ? static_cast<int32_t>(addr >> 4) : 0;
  return true;
}
inline bool objEquals(VM&, Slot* args, Slot* ret) {
  ret[0].i = args[0].ref == args[1].ref ? 1 : 0;
  return true;
}
// getClass().getName() + "@" + the hash code in hex, as in the JDK.
inline bool objToString(VM& vm, Slot* args, Slot* ret) {
  std::string text(args[0].ref->cls->name);
  for (char& ch : text) {
    if (ch == '/') ch = '.';
  }
  char hash[16];
  snprintf(hash, sizeof(hash), "%x", static_cast<unsigned>(reinterpret_cast<uintptr_t>(args[0].ref) >> 4));
  text += "@";
  text += hash;
  Object* s = vm.newString(text.c_str());
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

inline bool objGetClass(VM& vm, Slot* args, Slot* ret) {
  Object* m = vm.mirrorOf(args[0].ref->cls);
  if (!m) return false;
  ret[0].ref = m;
  return true;
}

// ---- java.lang.String -------------------------------------------------------
inline bool strInitEmpty(VM& vm, Slot* args, Slot*) {
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], 0);
  if (!arr) return false;
  args[0].ref->fields()[0].ref = arr;
  return true;
}
inline bool strInitChars(VM& vm, Slot* args, Slot*) {
  Object* src = args[1].ref;
  if (!src) return vm.throwNew("java/lang/NullPointerException", nullptr);
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], src->length);
  if (!arr) return false;
  memcpy(arr->data(), src->data(), src->length * sizeof(uint16_t));
  args[0].ref->fields()[0].ref = arr;
  return true;
}
inline bool strInitCopy(VM& vm, Slot* args, Slot*) {
  Object* src = args[1].ref;
  if (!src) return vm.throwNew("java/lang/NullPointerException", nullptr);
  args[0].ref->fields()[0].ref = charsOf(src);
  return true;
}
inline bool strLength(VM&, Slot* args, Slot* ret) {
  ret[0].i = static_cast<int32_t>(charsOf(args[0].ref)->length);
  return true;
}
inline bool strIsEmpty(VM&, Slot* args, Slot* ret) {
  ret[0].i = charsOf(args[0].ref)->length == 0 ? 1 : 0;
  return true;
}
inline bool strCharAt(VM& vm, Slot* args, Slot* ret) {
  Object* arr = charsOf(args[0].ref);
  int32_t idx = args[1].i;
  if (idx < 0 || static_cast<uint32_t>(idx) >= arr->length) {
    char msg[64];
    snprintf(msg, sizeof(msg), "index %d, length %u", static_cast<int>(idx), static_cast<unsigned>(arr->length));
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", msg);
  }
  ret[0].i = reinterpret_cast<const uint16_t*>(arr->data())[idx];
  return true;
}
inline bool strEquals(VM& vm, Slot* args, Slot* ret) {
  Object* self = args[0].ref;
  Object* other = args[1].ref;
  ret[0].i = 0;
  if (self == other) {
    ret[0].i = 1;
  } else if (vm.isInstance(other, vm.clsString_)) {
    Object* a = charsOf(self);
    Object* b = charsOf(other);
    if (a->length == b->length &&
        memcmp(a->data(), b->data(), a->length * sizeof(uint16_t)) == 0) {
      ret[0].i = 1;
    }
  }
  return true;
}
inline bool strHashCode(VM&, Slot* args, Slot* ret) {
  Object* arr = charsOf(args[0].ref);
  const uint16_t* u = reinterpret_cast<const uint16_t*>(arr->data());
  uint32_t h = 0;
  for (uint32_t i = 0; i < arr->length; i++) h = 31u * h + u[i];
  ret[0].i = static_cast<int32_t>(h);
  return true;
}
inline bool strToString(VM&, Slot* args, Slot* ret) {
  ret[0].ref = args[0].ref;
  return true;
}
inline bool strConcat(VM& vm, Slot* args, Slot* ret) {
  Object* a = charsOf(args[0].ref);
  Object* b = args[1].ref ? charsOf(args[1].ref) : nullptr;
  if (!b) return vm.throwNew("java/lang/NullPointerException", nullptr);
  uint32_t n = a->length + b->length;
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], n);
  if (!arr) return false;
  uint16_t* dst = reinterpret_cast<uint16_t*>(arr->data());
  memcpy(dst, a->data(), a->length * sizeof(uint16_t));
  memcpy(dst + a->length, b->data(), b->length * sizeof(uint16_t));
  Object* s = vm.makeString(arr);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}
inline bool strValueOfInt(VM& vm, Slot* args, Slot* ret) {
  char buf[16];
  snprintf(buf, sizeof(buf), "%d", static_cast<int>(args[0].i));
  Object* s = vm.newString(buf);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}
inline bool strValueOfLong(VM& vm, Slot* args, Slot* ret) {
  char buf[24];
  snprintf(buf, sizeof(buf), "%lld", static_cast<long long>(slotsToLong(args)));
  Object* s = vm.newString(buf);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}
inline bool strValueOfBool(VM& vm, Slot* args, Slot* ret) {
  Object* s = vm.newString(args[0].i ? "true" : "false");
  if (!s) return false;
  ret[0].ref = s;
  return true;
}
inline bool strValueOfChar(VM& vm, Slot* args, Slot* ret) {
  uint16_t unit = static_cast<uint16_t>(args[0].i);
  Object* s = vm.newStringUtf16(&unit, 1);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}
inline bool strValueOfObject(VM& vm, Slot* args, Slot* ret) {
  Object* text = nullptr;
  if (!vm.callToString(args[0].ref, text)) return false;
  if (!text) text = vm.newString("null");
  if (!text) return false;
  ret[0].ref = text;
  return true;
}

// ---- java.lang.StringBuilder (fields: value [C, count I) --------------------
inline bool sbInit(VM& vm, Slot* args, Slot*) {
  Object* sb = args[0].ref;
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], 16);
  if (!arr) return false;
  sb->fields()[0].ref = arr;
  sb->fields()[1].i = 0;
  return true;
}
inline bool sbAppendString(VM& vm, Slot* args, Slot* ret) {
  Object* sb = args[0].ref;
  Object* str = args[1].ref;
  if (!str) {
    appendAscii(vm, sb, "null");
  } else {
    Object* arr = charsOf(str);
    appendUnits(vm, sb, reinterpret_cast<const uint16_t*>(arr->data()), arr->length);
  }
  ret[0].ref = sb;
  return true;
}
inline bool sbAppendInt(VM& vm, Slot* args, Slot* ret) {
  char buf[16];
  snprintf(buf, sizeof(buf), "%d", static_cast<int>(args[1].i));
  appendAscii(vm, args[0].ref, buf);
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbAppendLong(VM& vm, Slot* args, Slot* ret) {
  char buf[24];
  snprintf(buf, sizeof(buf), "%lld", static_cast<long long>(slotsToLong(args + 1)));
  appendAscii(vm, args[0].ref, buf);
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbAppendChar(VM& vm, Slot* args, Slot* ret) {
  uint16_t unit = static_cast<uint16_t>(args[1].i);
  appendUnits(vm, args[0].ref, &unit, 1);
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbAppendBool(VM& vm, Slot* args, Slot* ret) {
  appendAscii(vm, args[0].ref, args[1].i ? "true" : "false");
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbAppendObject(VM& vm, Slot* args, Slot* ret) {
  Object* text = nullptr;
  if (!vm.callToString(args[1].ref, text)) return false;
  if (text) {
    Object* arr = charsOf(text);
    appendUnits(vm, args[0].ref, reinterpret_cast<const uint16_t*>(arr->data()), arr->length);
  } else {
    appendAscii(vm, args[0].ref, "null");
  }
  ret[0].ref = args[0].ref;
  return true;
}
// append(CharSequence, start, end): appends text[start, end) of the sequence's toString().
inline bool sbAppendSeqRange(VM& vm, Slot* args, Slot* ret) {
  Object* text = nullptr;
  if (!vm.callToString(args[1].ref, text)) return false;
  int32_t start = args[2].i, end = args[3].i;
  static const uint16_t kNull[4] = {'n', 'u', 'l', 'l'};
  const uint16_t* units = kNull;
  uint32_t length = 4;
  if (text) {
    Object* arr = charsOf(text);
    units = reinterpret_cast<const uint16_t*>(arr->data());
    length = arr->length;
  }
  if (start < 0 || end < start || static_cast<uint32_t>(end) > length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", "start/end out of range");
  }
  appendUnits(vm, args[0].ref, units + start, static_cast<uint32_t>(end - start));
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbAppendFloat(VM& vm, Slot* args, Slot* ret) {
  char buf[32];
  formatFloating(args[1].f, true, buf, sizeof(buf));
  appendAscii(vm, args[0].ref, buf);
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbAppendDouble(VM& vm, Slot* args, Slot* ret) {
  char buf[40];
  formatFloating(slotsToDouble(args + 1), false, buf, sizeof(buf));
  appendAscii(vm, args[0].ref, buf);
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbLength(VM&, Slot* args, Slot* ret) {
  ret[0].i = args[0].ref->fields()[1].i;
  return true;
}
inline bool sbToString(VM& vm, Slot* args, Slot* ret) {
  Object* sb = args[0].ref;
  Object* s = vm.newStringUtf16(reinterpret_cast<const uint16_t*>(sb->fields()[0].ref->data()),
                                static_cast<uint32_t>(sb->fields()[1].i));
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

// ---- java.lang.Throwable and subclasses (field 0: message, 1: cause, 2: trace) ----------------
// A frame of a stack trace is one string: "class<TAB>method<TAB>file<TAB>line" (line -1 when unknown).
// The frames of the running thread, innermost first (at most kMaxTraceFrames).
constexpr size_t kMaxTraceFrames = 1024;
inline std::string dottedName(const char* internalName);
inline std::string frameText(const Frame& f) {
  MethodInfo* m = f.method;
  ClassInfo* c = m->owner;
  int line = -1;
  if (m->lines) {
    // The entry with the largest pc not after the call (the instruction being executed).
    uint32_t best = 0;
    bool found = false;
    for (const auto& e : *m->lines) {
      if (e.first <= f.callPc && (!found || e.first >= best)) {
        best = e.first;
        line = e.second;
        found = true;
      }
    }
  }
  return dottedName(c->name) + "\t" + m->name + "\t" + (c->sourceFile ? *c->sourceFile : std::string()) + "\t" +
         std::to_string(line);
}
// An Object[] of the frame strings of the running thread (null on failure). The array is returned unrooted.
inline Object* traceArray(VM& vm) {
  size_t n = std::min(vm.frames_.size(), kMaxTraceFrames);
  Slot* base = vm.stackTop_;
  if (base + 1 > vm.stackEnd_) return nullptr;
  Object* arr = vm.allocArray(vm.arrayClassFor("[Ljava/lang/Object;"), static_cast<uint32_t>(n));
  if (!arr) return nullptr;
  base[0].ref = arr;  // rooted while the strings are made
  vm.stackTop_ = base + 1;
  for (size_t i = 0; i < n; i++) {
    const Frame& f = vm.frames_[vm.frames_.size() - 1 - i];
    Object* s = vm.newString(frameText(f).c_str());
    if (!s) {
      vm.stackTop_ = base;
      return nullptr;
    }
    reinterpret_cast<Object**>(arr->data())[i] = s;
  }
  vm.stackTop_ = base;
  return arr;
}
// Stores the frames of the running thread in the throwable's trace field.
inline bool attachTraceField(VM& vm, Object* t) {
  FieldInfo* f = vm.findField(t->cls, "trace", "[Ljava/lang/Object;");
  if (!f) return true;
  Object* arr = traceArray(vm);
  if (!arr) return false;
  t->fields()[f->slot].ref = arr;
  return true;
}
inline bool throwableInit0(VM& vm, Slot* args, Slot*) {
  args[0].ref->fields()[0].ref = nullptr;
  return attachTraceField(vm, args[0].ref);
}
inline bool throwableInit1(VM& vm, Slot* args, Slot*) {
  args[0].ref->fields()[0].ref = args[1].ref;
  return attachTraceField(vm, args[0].ref);
}
// Throwable(String, Throwable): the message and the cause (the cause is the second field).
inline bool throwableInit2(VM& vm, Slot* args, Slot*) {
  args[0].ref->fields()[0].ref = args[1].ref;
  args[0].ref->fields()[1].ref = args[2].ref;
  return attachTraceField(vm, args[0].ref);
}
// Throwable(Throwable): the cause, and the message is the cause's toString(), as in the JDK.
inline bool throwableInit3(VM& vm, Slot* args, Slot*) {
  Object* self = args[0].ref;
  Object* cause = args[1].ref;
  self->fields()[1].ref = cause;
  Object* text = nullptr;
  if (!vm.callToString(cause, text)) return false;
  self->fields()[0].ref = text;
  if (!attachTraceField(vm, self)) return false;
  return true;
}
inline bool throwableGetCause(VM&, Slot* args, Slot* ret) {
  ret[0].ref = args[0].ref->fields()[1].ref;
  return true;
}
inline std::string dottedName(const char* internalName);
// Throwable.toString(): the class name and, when there is one, ": " and the message. The message is
// that of getMessage(), which a subclass may override.
// The frames of a throwable's trace field, as strings (empty when there is none).
inline std::vector<std::string> throwableFrames(VM& vm, Object* t) {
  std::vector<std::string> out;
  FieldInfo* f = vm.findField(t->cls, "trace", "[Ljava/lang/Object;");
  Object* arr = f ? t->fields()[f->slot].ref : nullptr;
  if (!arr) return out;
  for (uint32_t i = 0; i < arr->length; i++) {
    char buf[1024];
    vm.stringToUtf8(reinterpret_cast<Object**>(arr->data())[i], buf, sizeof(buf));
    out.push_back(buf);
  }
  return out;
}
// "pkg.Cls.method(File.java:12)" for one frame string (as the JDK writes a StackTraceElement).
inline std::string frameDisplay(const std::string& frame) {
  size_t a = frame.find('\t');
  size_t b = frame.find('\t', a + 1);
  size_t c = frame.find('\t', b + 1);
  std::string cls = frame.substr(0, a), method = frame.substr(a + 1, b - a - 1);
  std::string file = frame.substr(b + 1, c - b - 1), line = frame.substr(c + 1);
  std::string where = file.empty() ? "Unknown Source" : file;
  if (!file.empty() && line != "-1") where += ":" + line;
  return cls + "." + method + "(" + where + ")";
}
// getStackTrace(): the frames as StackTraceElement objects (StackTraceElement.fromTrace).
inline bool throwableGetStackTrace(VM& vm, Slot* args, Slot* ret) {
  FieldInfo* f = vm.findField(args[0].ref->cls, "trace", "[Ljava/lang/Object;");
  Slot a[1];
  a[0].ref = f ? args[0].ref->fields()[f->slot].ref : nullptr;
  return vm.invokeStatic("java/lang/StackTraceElement", "fromTrace", "([Ljava/lang/Object;)[Ljava/lang/StackTraceElement;", a, ret);
}
// Thread.frames0(): the frames of the running thread (for Thread.getStackTrace of the current thread).
inline bool threadFrames(VM& vm, Slot*, Slot* ret) {
  Object* arr = traceArray(vm);
  if (!arr) return false;
  ret[0].ref = arr;
  return true;
}
// printStackTrace(): the exception, its frames, then its causes ("Caused by:"; frames shared with the enclosing
// exception are summarised as "... n more", as in the JDK).
inline bool throwableTraceText(VM& vm, Object* t, std::string& text) {
  std::vector<std::string> enclosing;
  bool first = true;
  for (int depth = 0; t && depth < 32; depth++) {
    Object* s = nullptr;
    if (!vm.callToString(t, s)) return false;
    char line[512];
    size_t n = vm.stringToUtf8(s, line, sizeof(line));
    text += first ? "" : "Caused by: ";
    text.append(line, n);
    text += "\n";
    std::vector<std::string> frames = throwableFrames(vm, t);
    size_t common = 0;
    if (!first) {
      while (common < frames.size() && common < enclosing.size() &&
             frames[frames.size() - 1 - common] == enclosing[enclosing.size() - 1 - common]) {
        common++;
      }
    }
    for (size_t i = 0; i + common < frames.size(); i++) text += "\tat " + frameDisplay(frames[i]) + "\n";
    if (common) text += "\t... " + std::to_string(common) + " more\n";
    enclosing = frames;
    first = false;
    Object* next = t->fields()[1].ref;  // the cause field (after the message)
    if (next == t) break;
    t = next;
  }
  return true;
}
inline bool throwablePrintStackTrace(VM& vm, Slot* args, Slot*) {
  std::string text;
  if (!throwableTraceText(vm, args[0].ref, text)) return false;
  vm.emit(text.data(), text.size());
  return true;
}
inline bool throwableToString(VM& vm, Slot* args, Slot* ret) {
  Object* self = args[0].ref;
  std::string text = dottedName(self->cls->name);
  MethodInfo* getMessage = vm.findVirtual(self->cls, "getMessage", "()Ljava/lang/String;");
  if (getMessage) {
    Slot* base = vm.stackTop_;
    if (base + getMessage->maxLocals + getMessage->maxStack > vm.stackEnd_) {
      return vm.throwNew("java/lang/StackOverflowError", nullptr);
    }
    base[0].ref = self;
    if (!vm.invokeMethod(getMessage, base)) return false;
    if (Object* msg = base[0].ref) {
      char utf8[512];
      vm.stringToUtf8(msg, utf8, sizeof(utf8));
      text += ": ";
      text += utf8;
    }
  }
  Object* s = vm.newString(text.c_str());
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

inline bool throwableGetMessage(VM&, Slot* args, Slot* ret) {
  ret[0].ref = args[0].ref->fields()[0].ref;
  return true;
}

// ---- java.lang.System -------------------------------------------------------
inline bool sysCurrentTimeMillis(VM&, Slot*, Slot* ret) {
  longToSlots(defaultWallMillis(), ret);
  return true;
}
inline bool sysNanoTime(VM& vm, Slot*, Slot* ret) {
  longToSlots(static_cast<int64_t>(vm.millis()) * 1000000LL, ret);
  return true;
}
/**
 * No system properties are configured on a device: lookups return the default.
 * The values of the standard properties that libraries commonly read; others are unset.
 * Properties set by System.setProperty (and removed by clearProperty) take precedence.
 */
struct UserProperty {
  bool removed;
  std::string value;
};
inline std::map<std::string, UserProperty>& userProperties() {
  static std::map<std::string, UserProperty> props;
  return props;
}
// The text of a string object (property names and values are short).
inline std::string propertyText(VM& vm, Object* str) {
  char buf[512];
  vm.stringToUtf8(str, buf, sizeof(buf));
  return std::string(buf);
}
inline const char* sysPropertyValue(VM& vm, Object* key) {
  if (!key) return nullptr;
  std::string name = propertyText(vm, key);
  auto it = userProperties().find(name);
  if (it != userProperties().end()) return it->second.removed ? nullptr : it->second.value.c_str();
  if (!strcmp(name.c_str(), "user.dir")) {
    static std::string cwd;
    cwd = fileSystem() ? fileSystem()->workingDirectory() : std::string("/");
    return cwd.c_str();
  }
  if (!strcmp(name.c_str(), "java.io.tmpdir")) {
    static std::string tmp;
    tmp = fileSystem() ? fileSystem()->tempDirectory() : std::string("/tmp");
    return tmp.c_str();
  }
  if (!strcmp(name.c_str(), "line.separator")) return "\n";
  if (!strcmp(name.c_str(), "file.separator")) return "/";
  if (!strcmp(name.c_str(), "path.separator")) return ":";
  if (!strcmp(name.c_str(), "java.version")) return "1.8.0";
  if (!strcmp(name.c_str(), "os.name")) return "TinyJVM";
  return nullptr;
}
// Class resources: the VM has none, so the lookups are null (no class loader object either).
inline bool sysNullResult(VM&, Slot*, Slot* ret) {
  ret[0].ref = nullptr;
  return true;
}
// The VM has no security manager: System.getSecurityManager() returns null, as on a JVM without one.
inline bool sysGetSecurityManager(VM&, Slot*, Slot* ret) {
  ret[0].ref = nullptr;
  return true;
}
// getenv(): the environment of a device is empty (java/util/StandardProperties), so the lookup is null.
inline bool sysGetenv(VM& vm, Slot*, Slot* ret) {
  return vm.invokeStatic("java/util/StandardProperties", "environment", "()Ljava/util/Map;", nullptr, ret);
}
inline bool sysGetenv1(VM&, Slot*, Slot* ret) {
  ret[0].ref = nullptr;
  return true;
}
// getProperties(): a Properties object with the standard properties (java/util/StandardProperties).
inline bool sysGetProperties(VM& vm, Slot*, Slot* ret) {
  return vm.invokeStatic("java/util/StandardProperties", "create", "()Ljava/util/Properties;", nullptr, ret);
}
// PropertyNative.userNames(): the names set with setProperty or cleared with clearProperty (StandardProperties
// applies them to the properties of getProperties()).
inline bool sysUserPropertyNames(VM& vm, Slot*, Slot* ret) {
  std::vector<std::string> names;
  for (const auto& e : userProperties()) names.push_back(e.first);
  Object* arr = vm.allocArray(vm.arrayClassFor("[Ljava/lang/String;"), static_cast<uint32_t>(names.size()));
  if (!arr) return false;
  for (size_t i = 0; i < names.size(); i++) {
    Object* s = vm.newString(names[i].c_str());
    if (!s) return false;
    reinterpret_cast<Object**>(arr->data())[i] = s;
  }
  ret[0].ref = arr;
  return true;
}
// setProperty(key, value): returns the previous value (null when there was none).
inline bool sysSetProperty(VM& vm, Slot* args, Slot* ret) {
  if (!args[0].ref || !args[1].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  std::string key = propertyText(vm, args[0].ref);
  std::string value = propertyText(vm, args[1].ref);
  const char* old = sysPropertyValue(vm, args[0].ref);
  std::string previous = old ? old : "";
  bool had = old != nullptr;
  userProperties()[key] = UserProperty{false, value};
  ret[0].ref = nullptr;
  if (had) {
    Object* s = vm.newString(previous.c_str());
    if (!s) return false;
    ret[0].ref = s;
  }
  return true;
}
inline bool sysClearProperty(VM& vm, Slot* args, Slot* ret) {
  if (!args[0].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  std::string key = propertyText(vm, args[0].ref);
  const char* old = sysPropertyValue(vm, args[0].ref);
  std::string previous = old ? old : "";
  bool had = old != nullptr;
  userProperties()[key] = UserProperty{true, ""};
  ret[0].ref = nullptr;
  if (had) {
    Object* s = vm.newString(previous.c_str());
    if (!s) return false;
    ret[0].ref = s;
  }
  return true;
}
inline bool sysGetProperty1(VM& vm, Slot* args, Slot* ret) {
  ret[0].ref = nullptr;
  const char* value = sysPropertyValue(vm, args[0].ref);
  if (!value) return true;
  Object* s = vm.newString(value);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}
// System.console(): the VM has no terminal of its own, so there is no console (as when the JDK runs with
// its streams redirected).
inline bool sysConsole(VM&, Slot*, Slot* ret) {
  ret[0].ref = nullptr;
  return true;
}
inline bool sysGetProperty2(VM& vm, Slot* args, Slot* ret) {
  ret[0].ref = args[1].ref;
  const char* value = sysPropertyValue(vm, args[0].ref);
  if (!value) return true;
  Object* s = vm.newString(value);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}
inline bool sysLineSeparator(VM& vm, Slot*, Slot* ret) {
  Object* s = vm.newString("\n");
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

inline bool sysArrayCopy(VM& vm, Slot* args, Slot*) {
  Object* src = args[0].ref;
  int32_t srcPos = args[1].i;
  Object* dst = args[2].ref;
  int32_t dstPos = args[3].i;
  int32_t len = args[4].i;
  if (!src || !dst) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (!src->isArray || !dst->isArray || src->elemType != dst->elemType) {
    return vm.throwNew("java/lang/ArrayStoreException", nullptr);
  }
  if (srcPos < 0 || dstPos < 0 || len < 0 ||
      static_cast<uint32_t>(srcPos) + static_cast<uint32_t>(len) > src->length ||
      static_cast<uint32_t>(dstPos) + static_cast<uint32_t>(len) > dst->length) {
    return vm.throwNew("java/lang/ArrayIndexOutOfBoundsException", "arraycopy: index out of bounds");
  }
  size_t es = elemSize(src->elemType);
  memmove(dst->data() + static_cast<size_t>(dstPos) * es,
          src->data() + static_cast<size_t>(srcPos) * es, static_cast<size_t>(len) * es);
  return true;
}

// ---- java.io.PrintStream (field 0: fd I) ------------------------------------
// Kind: 0 no value, 1 Z, 2 C, 3 I, 4 J, 5 F, 6 D, 7 String, 8 Object
// PrintStream(OutputStream): the bytes written to the stream go to that stream (field `target`, slot 1);
// a PrintStream without a target writes to the VM output.
inline bool printToTarget(VM& vm, Object* self, const char* data, size_t n) {
  Object* target = self->fields()[1].ref;
  if (!target) {
    vm.emit(data, n);
    return true;
  }
  Slot* base = vm.stackTop_;
  if (base + 4 > vm.stackEnd_) return vm.throwNew("java/lang/StackOverflowError", nullptr);
  base[0].ref = target;  // kept on the stack while the array is allocated
  vm.stackTop_ = base + 1;
  Object* arr = vm.allocArray(vm.primArray_[T_BYTE], static_cast<uint32_t>(n));
  if (!arr) {
    vm.stackTop_ = base;
    return false;
  }
  if (n) memcpy(arr->data(), data, n);
  base[0].ref = target;
  base[1].ref = arr;
  base[2].i = 0;
  base[3].i = static_cast<int32_t>(n);
  vm.stackTop_ = base + 4;
  MethodInfo* w = vm.findVirtual(target->cls, "write", "([BII)V");
  bool ok = w && vm.invokeMethod(w, base);
  if (!w) vm.throwNew("java/lang/AbstractMethodError", "write");
  vm.stackTop_ = base;
  return ok;
}
// The print methods: the text is captured when the stream wraps another, then written to it.
template <int Kind, bool NewLine>
inline bool printBody(VM& vm, Slot* args, Slot* ret);
template <int Kind, bool NewLine>
inline bool printImpl(VM& vm, Slot* args, Slot* ret) {
  Object* self = args[0].ref;
  if (!self || !self->fields()[1].ref) return printBody<Kind, NewLine>(vm, args, ret);
  std::string text;
  std::string* saved = vm.capture_;
  vm.capture_ = &text;
  bool ok = printBody<Kind, NewLine>(vm, args, ret);
  vm.capture_ = saved;
  return ok && printToTarget(vm, self, text.data(), text.size());
}
template <int Kind, bool NewLine>
inline bool printBody(VM& vm, Slot* args, Slot* ret) {
  (void)ret;
  char buf[48];
  switch (Kind) {
    case 0:
      break;
    case 1:
      vm.emit(args[1].i ? "true" : "false", args[1].i ? 4 : 5);
      break;
    case 2: {
      uint16_t unit = static_cast<uint16_t>(args[1].i);
      Object* tmp = vm.newStringUtf16(&unit, 1);
      if (!tmp) return false;
      emitString(vm, tmp);
      break;
    }
    case 3:
      snprintf(buf, sizeof(buf), "%d", static_cast<int>(args[1].i));
      vm.emit(buf, strlen(buf));
      break;
    case 4:
      snprintf(buf, sizeof(buf), "%lld", static_cast<long long>(slotsToLong(args + 1)));
      vm.emit(buf, strlen(buf));
      break;
    case 5:
      formatFloating(args[1].f, true, buf, sizeof(buf));
      vm.emit(buf, strlen(buf));
      break;
    case 6:
      formatFloating(slotsToDouble(args + 1), false, buf, sizeof(buf));
      vm.emit(buf, strlen(buf));
      break;
    case 7:
      emitString(vm, args[1].ref);
      break;
    default: {
      Object* text = nullptr;
      if (!vm.callToString(args[1].ref, text)) return false;
      emitString(vm, text);  // prints "null" for a null reference
      break;
    }
  }
  if (NewLine) vm.emit("\n", 1);
  return true;
}

inline bool printFlush(VM& vm, Slot* args, Slot*) {
  Object* target = args[0].ref ? args[0].ref->fields()[1].ref : nullptr;
  if (!target) return true;
  Slot* base = vm.stackTop_;
  if (base + 2 > vm.stackEnd_) return vm.throwNew("java/lang/StackOverflowError", nullptr);
  base[0].ref = target;
  vm.stackTop_ = base + 1;
  MethodInfo* f = vm.findVirtual(target->cls, "flush", "()V");
  bool ok = f && vm.invokeMethod(f, base);
  if (!f) ok = vm.throwNew("java/lang/AbstractMethodError", "flush");
  vm.stackTop_ = base;
  return ok;
}
// new PrintStream(OutputStream) and new PrintStream(OutputStream, boolean): wraps the stream.
inline bool printInitStream(VM& vm, Slot* args, Slot*) {
  if (!args[1].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  args[0].ref->fields()[1].ref = args[1].ref;
  return true;
}// write(int), write(byte[]) and write(byte[], int, int): the bytes go to the output as they are.
inline bool printWriteByte(VM& vm, Slot* args, Slot*) {
  char c = static_cast<char>(args[1].i & 0xff);
  return printToTarget(vm, args[0].ref, &c, 1);
}
inline bool printWriteRange(VM& vm, Slot* args, Slot*) {
  Object* arr = args[1].ref;
  int32_t off = args[2].i, len = args[3].i;
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > arr->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", nullptr);
  }
  return printToTarget(vm, args[0].ref, reinterpret_cast<const char*>(arr->data()) + off, static_cast<size_t>(len));
}
inline bool printWriteAll(VM& vm, Slot* args, Slot* ret) {
  Slot a[4];
  a[0] = args[0];
  a[1] = args[1];
  a[2].i = 0;
  a[3].i = args[1].ref ? static_cast<int32_t>(args[1].ref->length) : 0;
  if (!args[1].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  return printWriteRange(vm, a, ret);
}

// ---- java.lang.Math ---------------------------------------------------------
inline bool mathAbsInt(VM&, Slot* args, Slot* ret) {
  int32_t v = args[0].i;
  ret[0].i = v < 0 ? static_cast<int32_t>(0u - static_cast<uint32_t>(v)) : v;
  return true;
}
inline bool mathMaxInt(VM&, Slot* args, Slot* ret) {
  ret[0].i = args[0].i > args[1].i ? args[0].i : args[1].i;
  return true;
}
inline bool mathMinInt(VM&, Slot* args, Slot* ret) {
  ret[0].i = args[0].i < args[1].i ? args[0].i : args[1].i;
  return true;
}
inline bool mathSqrt(VM&, Slot* args, Slot* ret) {
  doubleToSlots(sqrt(slotsToDouble(args)), ret);
  return true;
}
inline bool mathPow(VM&, Slot* args, Slot* ret) {
  doubleToSlots(pow(slotsToDouble(args), slotsToDouble(args + 2)), ret);
  return true;
}
inline bool mathFloor(VM&, Slot* args, Slot* ret) {
  doubleToSlots(floor(slotsToDouble(args)), ret);
  return true;
}

// Math.round(double) and Math.round(float): floor(x + 1/2), NaN as 0, saturated to the result type.
inline bool mathRoundDouble(VM&, Slot* args, Slot* ret) {
  double x = slotsToDouble(args);
  int64_t r;
  if (std::isnan(x)) {
    r = 0;
  } else if (x >= 9.2233720368547758e18) {
    r = INT64_MAX;
  } else if (x <= -9.2233720368547758e18) {
    r = INT64_MIN;
  } else {
    r = static_cast<int64_t>(std::floor(x + 0.5));
  }
  longToSlots(r, ret);
  return true;
}
inline bool mathRoundFloat(VM&, Slot* args, Slot* ret) {
  float x = args[0].f;
  int32_t r;
  if (std::isnan(x)) {
    r = 0;
  } else if (x >= 2147483647.0f) {
    r = INT32_MAX;
  } else if (x <= -2147483648.0f) {
    r = INT32_MIN;
  } else {
    r = static_cast<int32_t>(std::floor(static_cast<double>(x) + 0.5));
  }
  ret[0].i = r;
  return true;
}
inline bool mathCeil(VM&, Slot* args, Slot* ret) {
  doubleToSlots(ceil(slotsToDouble(args)), ret);
  return true;
}

// ---- java.lang.String: extended API (Java 8 surface, ASCII case mapping) ----
inline bool strRequireNonNull(VM& vm, Object* o) {
  if (!o) return vm.throwNew("java/lang/NullPointerException", nullptr);
  return true;
}
inline uint32_t strLen(Object* s) { return charsOf(s)->length; }
inline const uint16_t* strUnits(Object* s) {
  return reinterpret_cast<const uint16_t*>(charsOf(s)->data());
}
// String.chars(): the characters as an IntStream (java/util/stream/IntStream.ofChars).
inline bool strChars(VM& vm, Slot* args, Slot* ret) {
  uint32_t n = strLen(args[0].ref);
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], n);
  if (!arr) return false;
  if (n) memcpy(arr->data(), strUnits(args[0].ref), static_cast<size_t>(n) * 2);
  Slot a[1];
  a[0].ref = arr;
  return vm.invokeStatic("java/util/stream/IntStream", "ofChars", "([C)Ljava/util/stream/IntStream;", a, ret);
}
inline bool strReturnUnits(VM& vm, const uint16_t* p, uint32_t n, Slot* ret) {
  Object* s = vm.newStringUtf16(p, n);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}
inline uint16_t asciiLower(uint16_t c) { return (c >= 'A' && c <= 'Z') ? c + 32 : c; }
inline uint16_t asciiUpper(uint16_t c) { return (c >= 'a' && c <= 'z') ? c - 32 : c; }

// Index of needle in hay at or after `from`, or -1.
inline int32_t findUnits(const uint16_t* hay, uint32_t hn, const uint16_t* nd, uint32_t nn,
                         uint32_t from) {
  if (from > hn) return nn == 0 ? static_cast<int32_t>(hn) : -1;
  if (nn == 0) return static_cast<int32_t>(from);
  for (uint32_t i = from; i + nn <= hn; i++) {
    if (hay[i] == nd[0] && memcmp(hay + i, nd, nn * sizeof(uint16_t)) == 0) {
      return static_cast<int32_t>(i);
    }
  }
  return -1;
}

// Last index of needle that starts at or before `from`, or -1.
inline int32_t findLastUnits(const uint16_t* hay, uint32_t hn, const uint16_t* nd, uint32_t nn,
                             int64_t from) {
  if (nn > hn) return -1;
  int64_t start = from;
  if (start > static_cast<int64_t>(hn - nn)) start = hn - nn;
  for (int64_t i = start; i >= 0; i--) {
    if (memcmp(hay + i, nd, nn * sizeof(uint16_t)) == 0) return static_cast<int32_t>(i);
  }
  return -1;
}

inline bool strThrowIndex(VM& vm, const char* what, int64_t begin, int64_t end, int64_t len) {
  char msg[96];
  snprintf(msg, sizeof(msg), "%s %lld, end %lld, length %lld", what,
           static_cast<long long>(begin), static_cast<long long>(end), static_cast<long long>(len));
  return vm.throwNew("java/lang/StringIndexOutOfBoundsException", msg);
}

inline bool strEqualsIgnoreCase(VM&, Slot* args, Slot* ret) {
  Object* self = args[0].ref;
  Object* other = args[1].ref;
  ret[0].i = 0;
  if (!other) return true;
  if (self == other) {
    ret[0].i = 1;
    return true;
  }
  uint32_t n = strLen(self);
  if (n != strLen(other)) return true;
  const uint16_t* a = strUnits(self);
  const uint16_t* b = strUnits(other);
  for (uint32_t i = 0; i < n; i++) {
    if (asciiUpper(a[i]) != asciiUpper(b[i])) return true;
  }
  ret[0].i = 1;
  return true;
}

inline bool strCompareTo(VM&, Slot* args, Slot* ret) {
  const uint16_t* a = strUnits(args[0].ref);
  const uint16_t* b = strUnits(args[1].ref);
  uint32_t la = strLen(args[0].ref), lb = strLen(args[1].ref);
  uint32_t n = la < lb ? la : lb;
  for (uint32_t i = 0; i < n; i++) {
    if (a[i] != b[i]) {
      ret[0].i = static_cast<int32_t>(a[i]) - static_cast<int32_t>(b[i]);
      return true;
    }
  }
  ret[0].i = static_cast<int32_t>(la) - static_cast<int32_t>(lb);
  return true;
}

// Bridge for Comparable<T>.compareTo(Object), which javac emits for user classes.
inline bool strCompareToObject(VM& vm, Slot* args, Slot* ret) {
  if (!args[1].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (!vm.isInstance(args[1].ref, vm.clsString_)) {
    return vm.throwNew("java/lang/ClassCastException", args[1].ref->cls->name);
  }
  return strCompareTo(vm, args, ret);
}

// String's static initializer: String.CASE_INSENSITIVE_ORDER is the comparator of java/lang/CaseInsensitiveOrder.
inline bool strClinit(VM& vm, Slot*, Slot*) {
  Slot* field = vm.staticField("java/lang/String", "CASE_INSENSITIVE_ORDER");
  Slot comparator[1];
  if (!vm.invokeStatic("java/lang/CaseInsensitiveOrder", "instance", "()Ljava/util/Comparator;", nullptr, comparator)) {
    return false;
  }
  if (field) field->ref = comparator[0].ref;
  return true;
}
inline bool strCompareToIgnoreCase(VM&, Slot* args, Slot* ret) {
  const uint16_t* a = strUnits(args[0].ref);
  const uint16_t* b = strUnits(args[1].ref);
  uint32_t la = strLen(args[0].ref), lb = strLen(args[1].ref);
  uint32_t n = la < lb ? la : lb;
  for (uint32_t i = 0; i < n; i++) {
    uint16_t x = asciiUpper(a[i]), y = asciiUpper(b[i]);
    if (x != y) {
      ret[0].i = static_cast<int32_t>(x) - static_cast<int32_t>(y);
      return true;
    }
  }
  ret[0].i = static_cast<int32_t>(la) - static_cast<int32_t>(lb);
  return true;
}

inline bool strSubstring1(VM& vm, Slot* args, Slot* ret) {
  int32_t begin = args[1].i;
  uint32_t len = strLen(args[0].ref);
  if (begin < 0 || static_cast<uint32_t>(begin) > len) {
    return strThrowIndex(vm, "begin", begin, len, len);
  }
  return strReturnUnits(vm, strUnits(args[0].ref) + begin, len - begin, ret);
}

inline bool strSubstring2(VM& vm, Slot* args, Slot* ret) {
  int32_t begin = args[1].i, end = args[2].i;
  uint32_t len = strLen(args[0].ref);
  if (begin < 0 || end > static_cast<int32_t>(len) || begin > end) {
    return strThrowIndex(vm, "begin", begin, end, len);
  }
  return strReturnUnits(vm, strUnits(args[0].ref) + begin, end - begin, ret);
}

inline bool strIndexOfChar(VM&, Slot* args, Slot* ret) {
  const uint16_t* h = strUnits(args[0].ref);
  uint32_t n = strLen(args[0].ref);
  uint16_t c = static_cast<uint16_t>(args[1].i);
  for (uint32_t i = 0; i < n; i++) {
    if (h[i] == c) {
      ret[0].i = static_cast<int32_t>(i);
      return true;
    }
  }
  ret[0].i = -1;
  return true;
}

inline bool strIndexOfCharFrom(VM&, Slot* args, Slot* ret) {
  const uint16_t* h = strUnits(args[0].ref);
  uint32_t n = strLen(args[0].ref);
  uint16_t c = static_cast<uint16_t>(args[1].i);
  int32_t from = args[2].i < 0 ? 0 : args[2].i;
  ret[0].i = -1;
  for (uint32_t i = static_cast<uint32_t>(from); i < n; i++) {
    if (h[i] == c) {
      ret[0].i = static_cast<int32_t>(i);
      break;
    }
  }
  return true;
}

inline bool strLastIndexOfChar(VM&, Slot* args, Slot* ret) {
  const uint16_t* h = strUnits(args[0].ref);
  uint16_t c = static_cast<uint16_t>(args[1].i);
  ret[0].i = -1;
  for (int64_t i = static_cast<int64_t>(strLen(args[0].ref)) - 1; i >= 0; i--) {
    if (h[i] == c) {
      ret[0].i = static_cast<int32_t>(i);
      break;
    }
  }
  return true;
}

inline bool strLastIndexOfCharFrom(VM&, Slot* args, Slot* ret) {
  const uint16_t* h = strUnits(args[0].ref);
  uint16_t c = static_cast<uint16_t>(args[1].i);
  int64_t from = args[2].i;
  int64_t n = strLen(args[0].ref);
  if (from >= n) from = n - 1;
  ret[0].i = -1;
  for (int64_t i = from; i >= 0; i--) {
    if (h[i] == c) {
      ret[0].i = static_cast<int32_t>(i);
      break;
    }
  }
  return true;
}

inline bool strIndexOfString(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  ret[0].i = findUnits(strUnits(args[0].ref), strLen(args[0].ref), strUnits(args[1].ref),
                       strLen(args[1].ref), 0);
  return true;
}

inline bool strIndexOfStringFrom(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  int32_t from = args[2].i < 0 ? 0 : args[2].i;
  ret[0].i = findUnits(strUnits(args[0].ref), strLen(args[0].ref), strUnits(args[1].ref),
                       strLen(args[1].ref), static_cast<uint32_t>(from));
  return true;
}

inline bool strLastIndexOfString(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  ret[0].i = findLastUnits(strUnits(args[0].ref), strLen(args[0].ref), strUnits(args[1].ref),
                           strLen(args[1].ref), static_cast<int64_t>(strLen(args[0].ref)));
  return true;
}

inline bool strLastIndexOfStringFrom(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  ret[0].i = findLastUnits(strUnits(args[0].ref), strLen(args[0].ref), strUnits(args[1].ref),
                           strLen(args[1].ref), args[2].i);
  return true;
}

inline bool strStartsWith(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  uint32_t n = strLen(args[1].ref);
  ret[0].i = n <= strLen(args[0].ref) &&
             memcmp(strUnits(args[0].ref), strUnits(args[1].ref), n * 2) == 0;
  return true;
}

inline bool strStartsWithOffset(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  int32_t off = args[2].i;
  uint32_t n = strLen(args[1].ref);
  uint32_t len = strLen(args[0].ref);
  ret[0].i = off >= 0 && static_cast<uint32_t>(off) <= len && n <= len - off &&
             memcmp(strUnits(args[0].ref) + off, strUnits(args[1].ref), n * 2) == 0;
  return true;
}

inline bool strEndsWith(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  uint32_t n = strLen(args[1].ref);
  uint32_t len = strLen(args[0].ref);
  ret[0].i = n <= len &&
             memcmp(strUnits(args[0].ref) + (len - n), strUnits(args[1].ref), n * 2) == 0;
  return true;
}

// contains(CharSequence): the argument's toString() is searched.
inline bool strContains(VM& vm, Slot* args, Slot* ret) {
  Object* text = nullptr;
  if (!vm.callToString(args[1].ref, text)) return false;
  if (!text) return vm.throwNew("java/lang/NullPointerException", nullptr);
  ret[0].i = findUnits(strUnits(args[0].ref), strLen(args[0].ref), strUnits(text),
                       strLen(text), 0) >= 0;
  return true;
}

inline bool strContentEquals(VM& vm, Slot* args, Slot* ret) {
  Object* text = nullptr;
  if (!vm.callToString(args[1].ref, text)) return false;
  ret[0].i = 0;
  if (!text) return true;
  uint32_t n = strLen(args[0].ref);
  ret[0].i = n == strLen(text) && memcmp(strUnits(args[0].ref), strUnits(text), n * 2) == 0;
  return true;
}

// getChars(srcBegin, srcEnd, dst, dstBegin): copies characters into a char[].
inline bool strGetChars(VM& vm, Slot* args, Slot*) {
  int32_t b = args[1].i, e = args[2].i, d = args[4].i;
  Object* dst = args[3].ref;
  uint32_t n = strLen(args[0].ref);
  if (!dst) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (b < 0 || e > static_cast<int32_t>(n) || b > e || d < 0 ||
      static_cast<uint32_t>(d) + static_cast<uint32_t>(e - b) > dst->length) {
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", "getChars");
  }
  memcpy(reinterpret_cast<uint16_t*>(dst->data()) + d, strUnits(args[0].ref) + b,
         static_cast<size_t>(e - b) * 2);
  return true;
}

// regionMatches(toffset, other, ooffset, len) and the ignoreCase form.
inline bool strRegionMatchesImpl(Slot* args, Slot* ret, bool ignoreCase, int base) {
  // base: index of the first argument after the receiver (toffset) in args
  Object* self = args[0].ref;
  int32_t toff = args[base].i;
  Object* other = args[base + 1].ref;
  int32_t ooff = args[base + 2].i, len = args[base + 3].i;
  ret[0].i = 0;
  if (!other) return true;
  int64_t sl = strLen(self), ol = strLen(other);
  if (toff < 0 || ooff < 0 || toff + len > sl || ooff + len > ol) return true;
  const uint16_t* a = strUnits(self) + toff;
  const uint16_t* b = strUnits(other) + ooff;
  for (int32_t i = 0; i < len; i++) {
    uint16_t x = a[i], y = b[i];
    if (x != y && !(ignoreCase && asciiUpper(x) == asciiUpper(y))) return true;
  }
  ret[0].i = 1;
  return true;
}
inline bool strRegionMatches(VM&, Slot* args, Slot* ret) {
  return strRegionMatchesImpl(args, ret, false, 1);
}
inline bool strRegionMatchesIgnoreCase(VM&, Slot* args, Slot* ret) {
  return strRegionMatchesImpl(args, ret, args[1].i != 0, 2);
}

inline bool strReplaceChar(VM& vm, Slot* args, Slot* ret) {
  uint16_t from = static_cast<uint16_t>(args[1].i), to = static_cast<uint16_t>(args[2].i);
  uint32_t n = strLen(args[0].ref);
  std::vector<uint16_t> out(strUnits(args[0].ref), strUnits(args[0].ref) + n);
  for (uint16_t& c : out) {
    if (c == from) c = to;
  }
  return strReturnUnits(vm, out.data(), n, ret);
}

inline bool strReplaceSequence(VM& vm, Slot* args, Slot* ret) {
  Object* targetText = nullptr;
  Object* replText = nullptr;
  if (!vm.callToString(args[1].ref, targetText)) return false;
  if (!targetText) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (!vm.callToString(args[2].ref, replText)) return false;
  if (!replText) return vm.throwNew("java/lang/NullPointerException", nullptr);

  const uint16_t* h = strUnits(args[0].ref);
  uint32_t hn = strLen(args[0].ref);
  const uint16_t* t = strUnits(targetText);
  uint32_t tn = strLen(targetText);
  const uint16_t* r = strUnits(replText);
  uint32_t rn = strLen(replText);
  std::vector<uint16_t> out;
  if (tn == 0) {
    // An empty target matches between every character and at both ends.
    for (uint32_t i = 0; i <= hn; i++) {
      out.insert(out.end(), r, r + rn);
      if (i < hn) out.push_back(h[i]);
    }
  } else {
    uint32_t i = 0;
    while (i < hn) {
      int32_t at = findUnits(h, hn, t, tn, i);
      if (at < 0) break;
      out.insert(out.end(), h + i, h + at);
      out.insert(out.end(), r, r + rn);
      i = static_cast<uint32_t>(at) + tn;
    }
    out.insert(out.end(), h + i, h + hn);
  }
  return strReturnUnits(vm, out.data(), static_cast<uint32_t>(out.size()), ret);
}

inline bool strTrim(VM& vm, Slot* args, Slot* ret) {
  const uint16_t* h = strUnits(args[0].ref);
  uint32_t b = 0, e = strLen(args[0].ref);
  while (b < e && h[b] <= ' ') b++;
  while (e > b && h[e - 1] <= ' ') e--;
  return strReturnUnits(vm, h + b, e - b, ret);
}

inline bool strToUpperCase(VM& vm, Slot* args, Slot* ret) {
  uint32_t n = strLen(args[0].ref);
  std::vector<uint16_t> out(strUnits(args[0].ref), strUnits(args[0].ref) + n);
  for (uint16_t& c : out) c = asciiUpper(c);
  return strReturnUnits(vm, out.data(), n, ret);
}

inline bool strToLowerCase(VM& vm, Slot* args, Slot* ret) {
  uint32_t n = strLen(args[0].ref);
  std::vector<uint16_t> out(strUnits(args[0].ref), strUnits(args[0].ref) + n);
  for (uint16_t& c : out) c = asciiLower(c);
  return strReturnUnits(vm, out.data(), n, ret);
}

inline bool strToCharArray(VM& vm, Slot* args, Slot* ret) {
  uint32_t n = strLen(args[0].ref);
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], n);
  if (!arr) return false;
  memcpy(arr->data(), strUnits(args[0].ref), n * 2);
  ret[0].ref = arr;
  return true;
}

inline bool strCodePointAt(VM& vm, Slot* args, Slot* ret) {
  int32_t idx = args[1].i;
  uint32_t n = strLen(args[0].ref);
  if (idx < 0 || static_cast<uint32_t>(idx) >= n) {
    char msg[64];
    snprintf(msg, sizeof(msg), "index %d, length %u", static_cast<int>(idx), static_cast<unsigned>(n));
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", msg);
  }
  ret[0].i = strUnits(args[0].ref)[idx];  // BMP only; surrogates are not combined
  return true;
}

// Interning: the first equal string seen is returned for every later call.
inline bool strIntern(VM& vm, Slot* args, Slot* ret) {
  Object* self = args[0].ref;
  for (Object* o : vm.pinned_) {
    if (o->cls == vm.clsString_ && strLen(o) == strLen(self) &&
        memcmp(strUnits(o), strUnits(self), strLen(self) * 2) == 0) {
      ret[0].ref = o;
      return true;
    }
  }
  vm.pinned_.push_back(self);
  ret[0].ref = self;
  return true;
}

// split(regex): only literal patterns are supported (no regex metacharacters,
// or a backslash escaping one punctuation character).
inline void tempRootsPush(VM& vm, Object* o);
inline void tempRootsPop(VM& vm);

// String.format(format, args): delegates to java.lang.StringFormatter.format.
inline bool strFormat(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[0].ref)) return false;
  Slot call[2];
  call[0].ref = args[0].ref;  // format
  call[1].ref = args[1].ref;  // Object[] arguments (may be null)
  return vm.invokeStatic("java/lang/StringFormatter", "format",
                         "(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;", call, ret);
}
// String.replaceAll / replaceFirst(regex, replacement): delegate to java.util.regex.Pattern.
inline bool strReplaceWith(VM& vm, Slot* args, Slot* ret, const char* method) {
  if (!strRequireNonNull(vm, args[1].ref) || !strRequireNonNull(vm, args[2].ref)) return false;
  Slot call[3];
  call[0].ref = args[1].ref;  // regex
  call[1].ref = args[0].ref;  // input
  call[2].ref = args[2].ref;  // replacement
  return vm.invokeStatic("java/util/regex/Pattern", method,
                         "(Ljava/lang/String;Ljava/lang/CharSequence;Ljava/lang/String;)Ljava/lang/String;", call, ret);
}
inline bool strReplaceAll(VM& vm, Slot* args, Slot* ret) { return strReplaceWith(vm, args, ret, "replaceAll"); }
inline bool strReplaceFirst(VM& vm, Slot* args, Slot* ret) { return strReplaceWith(vm, args, ret, "replaceFirst"); }
// String.matches(regex): delegates to java.util.regex.Pattern.matches(regex, input).
inline bool strMatches(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  Slot call[2];
  call[0].ref = args[1].ref;  // regex
  call[1].ref = args[0].ref;  // input
  return vm.invokeStatic("java/util/regex/Pattern", "matches",
                         "(Ljava/lang/String;Ljava/lang/CharSequence;)Z", call, ret);
}
// String.split(regex, limit): a positive limit caps the number of parts, zero removes the
// trailing empty strings, a negative limit keeps them all.
inline bool strSplitLimit(VM& vm, Slot* args, int32_t limit, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  const uint16_t* h = strUnits(args[0].ref);
  uint32_t hn = strLen(args[0].ref);
  const uint16_t* re = strUnits(args[1].ref);
  uint32_t rn = strLen(args[1].ref);
  std::vector<uint16_t> delim;
  if (rn == 0) {
    return vm.throwNew("java/lang/UnsupportedOperationException", "split with an empty regex");
  }
  if (rn == 1 && !strchr(".$|()[{^?*+\\", static_cast<char>(re[0]))) {
    delim.push_back(re[0]);
  } else if (rn == 2 && re[0] == '\\' && re[1] < 128 && !isalnum(static_cast<int>(re[1]))) {
    delim.push_back(re[1]);
  } else {
    bool literal = true;
    for (uint32_t i = 0; i < rn; i++) {
      if (re[i] < 128 && strchr(".$|()[]{}^?*+\\", static_cast<char>(re[i]))) literal = false;
    }
    if (!literal) {
      // A regular expression: java.util.regex.Pattern splits it.
      Slot call[3];
      call[0].ref = args[1].ref;  // regex
      call[1].ref = args[0].ref;  // input
      call[2].i = limit;
      return vm.invokeStatic("java/util/regex/Pattern", "splitRegex",
                             "(Ljava/lang/String;Ljava/lang/CharSequence;I)[Ljava/lang/String;", call, ret);
    }
    delim.assign(re, re + rn);
  }

  std::vector<std::pair<uint32_t, uint32_t>> parts;  // [begin, end)
  uint32_t start = 0;
  uint32_t i = 0;
  while (i < hn) {
    if (limit > 0 && parts.size() + 1 >= static_cast<size_t>(limit)) break;
    int32_t at = findUnits(h, hn, delim.data(), static_cast<uint32_t>(delim.size()), i);
    if (at < 0) break;
    parts.push_back(std::make_pair(start, static_cast<uint32_t>(at)));
    start = static_cast<uint32_t>(at) + static_cast<uint32_t>(delim.size());
    i = start;
  }
  if (parts.empty()) {  // no delimiter found: the result is the string itself
    Object* arr = vm.allocArray(vm.arrayClassFor("[Ljava/lang/String;"), 1);
    if (!arr) return false;
    tempRootsPush(vm, arr);
    Object* self = vm.newStringUtf16(h, hn);
    tempRootsPop(vm);
    if (!self) return false;
    reinterpret_cast<Object**>(arr->data())[0] = self;
    ret[0].ref = arr;
    return true;
  }
  parts.push_back(std::make_pair(start, hn));
  if (limit == 0) {
    while (!parts.empty() && parts.back().first == parts.back().second) parts.pop_back();
  }

  uint32_t count = static_cast<uint32_t>(parts.size());
  Object* arr = vm.allocArray(vm.arrayClassFor("[Ljava/lang/String;"), count);
  if (!arr) return false;
  tempRootsPush(vm, arr);
  for (uint32_t k = 0; k < count; k++) {
    Object* piece = vm.newStringUtf16(h + parts[k].first, parts[k].second - parts[k].first);
    if (!piece) {
      tempRootsPop(vm);
      return false;
    }
    reinterpret_cast<Object**>(arr->data())[k] = piece;
  }
  tempRootsPop(vm);
  ret[0].ref = arr;
  return true;
}
inline bool strSplit(VM& vm, Slot* args, Slot* ret) { return strSplitLimit(vm, args, 0, ret); }
inline bool strSplitWithLimit(VM& vm, Slot* args, Slot* ret) {
  return strSplitLimit(vm, args, args[2].i, ret);
}

inline void tempRootsPush(VM& vm, Object* o) { vm.tempRoots_.push_back(o); }
inline void tempRootsPop(VM& vm) { vm.tempRoots_.pop_back(); }

// join(CharSequence delimiter, CharSequence[] elements)
inline bool strJoin(VM& vm, Slot* args, Slot* ret) {
  Object* delim = nullptr;
  if (!vm.callToString(args[0].ref, delim)) return false;
  if (!delim) return vm.throwNew("java/lang/NullPointerException", nullptr);
  Object* elements = args[1].ref;
  if (!elements) return vm.throwNew("java/lang/NullPointerException", nullptr);
  std::vector<uint16_t> out;
  Object** items = reinterpret_cast<Object**>(elements->data());
  for (uint32_t i = 0; i < elements->length; i++) {
    if (i > 0) out.insert(out.end(), strUnits(delim), strUnits(delim) + strLen(delim));
    Object* piece = nullptr;
    if (!vm.callToString(items[i], piece)) return false;
    if (!piece) {
      const uint16_t nul[4] = {'n', 'u', 'l', 'l'};
      out.insert(out.end(), nul, nul + 4);
    } else {
      out.insert(out.end(), strUnits(piece), strUnits(piece) + strLen(piece));
    }
  }
  return strReturnUnits(vm, out.data(), static_cast<uint32_t>(out.size()), ret);
}

enum CharsetKind { CS_UNKNOWN = 0, CS_UTF8, CS_LATIN1, CS_ASCII, CS_UTF16, CS_UTF16BE, CS_UTF16LE };
inline std::vector<uint16_t> decodeUtf8(const uint8_t* p, uint32_t n);

// UTF-16 decoding: a byte-order mark selects the order (UTF-16 defaults to big-endian).
inline std::vector<uint16_t> decodeUtf16(const uint8_t* p, uint32_t n, CharsetKind kind) {
  bool little = kind == CS_UTF16LE;
  uint32_t i = 0;
  if (kind == CS_UTF16 && n >= 2) {
    if (p[0] == 0xFF && p[1] == 0xFE) {
      little = true;
      i = 2;
    } else if (p[0] == 0xFE && p[1] == 0xFF) {
      i = 2;
    }
  }
  std::vector<uint16_t> units;
  for (; i + 1 < n; i += 2) {
    units.push_back(little ? static_cast<uint16_t>(p[i] | (p[i + 1] << 8))
                           : static_cast<uint16_t>((p[i] << 8) | p[i + 1]));
  }
  return units;
}

// Charsets supported by name: UTF-8, ISO-8859-1, US-ASCII and UTF-16.

inline CharsetKind charsetByName(const char* name) {
  std::string n(name);
  for (char& c : n) c = static_cast<char>(toupper(static_cast<unsigned char>(c)));
  if (n == "UTF-8" || n == "UTF8") return CS_UTF8;
  if (n == "ISO-8859-1" || n == "ISO8859_1" || n == "LATIN1") return CS_LATIN1;
  if (n == "US-ASCII" || n == "ASCII") return CS_ASCII;
  if (n == "UTF-16") return CS_UTF16;
  if (n == "UTF-16BE") return CS_UTF16BE;
  if (n == "UTF-16LE") return CS_UTF16LE;
  return CS_UNKNOWN;
}

inline std::vector<uint8_t> encodeUnits(const uint16_t* u, uint32_t n, CharsetKind kind) {
  std::vector<uint8_t> out;
  if (kind == CS_UTF16 || kind == CS_UTF16BE || kind == CS_UTF16LE) {
    if (kind == CS_UTF16) {  // big-endian byte-order mark, as the JDK writes
      out.push_back(0xFE);
      out.push_back(0xFF);
    }
    for (uint32_t i = 0; i < n; i++) {
      if (kind == CS_UTF16LE) {
        out.push_back(static_cast<uint8_t>(u[i] & 0xFF));
        out.push_back(static_cast<uint8_t>(u[i] >> 8));
      } else {
        out.push_back(static_cast<uint8_t>(u[i] >> 8));
        out.push_back(static_cast<uint8_t>(u[i] & 0xFF));
      }
    }
    return out;
  }
  for (uint32_t i = 0; i < n; i++) {
    uint32_t c = u[i];
    if (kind == CS_LATIN1 || kind == CS_ASCII) {
      uint32_t limit = kind == CS_LATIN1 ? 0xFF : 0x7F;
      out.push_back(c <= limit ? static_cast<uint8_t>(c) : '?');
    } else if (c < 0x80) {
      out.push_back(static_cast<uint8_t>(c));
    } else if (c < 0x800) {
      out.push_back(static_cast<uint8_t>(0xC0 | (c >> 6)));
      out.push_back(static_cast<uint8_t>(0x80 | (c & 0x3F)));
    } else {
      out.push_back(static_cast<uint8_t>(0xE0 | (c >> 12)));
      out.push_back(static_cast<uint8_t>(0x80 | ((c >> 6) & 0x3F)));
      out.push_back(static_cast<uint8_t>(0x80 | (c & 0x3F)));
    }
  }
  return out;
}

inline bool strGetBytesCharset(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  char name[64];
  vm.stringToUtf8(args[1].ref, name, sizeof(name));
  CharsetKind kind = charsetByName(name);
  if (kind == CS_UNKNOWN) return vm.throwNew("java/io/UnsupportedEncodingException", name);
  std::vector<uint8_t> bytes = encodeUnits(strUnits(args[0].ref), strLen(args[0].ref), kind);
  Object* arr = vm.allocArray(vm.primArray_[T_BYTE], static_cast<uint32_t>(bytes.size()));
  if (!arr) return false;
  if (!bytes.empty()) memcpy(arr->data(), bytes.data(), bytes.size());
  ret[0].ref = arr;
  return true;
}

// String(byte[] bytes, int offset, int length [, String charsetName]) and
// String(byte[] bytes, int offset, int length): the range is decoded.
// String(int[] codePoints, int offset, int count)
inline bool strInitCodePoints(VM& vm, Slot* args, Slot*) {
  Object* cps = args[1].ref;
  int32_t off = args[2].i, count = args[3].i;
  if (!cps) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || count < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(count) > cps->length) {
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", "offset/count out of range");
  }
  std::vector<uint16_t> units;
  const int32_t* values = reinterpret_cast<const int32_t*>(cps->data()) + off;
  for (int32_t i = 0; i < count; i++) {
    uint32_t cp = static_cast<uint32_t>(values[i]);
    if (cp > 0x10FFFF) return vm.throwNew("java/lang/IllegalArgumentException", "invalid code point");
    if (cp >= 0x10000) {
      cp -= 0x10000;
      units.push_back(static_cast<uint16_t>(0xD800 + (cp >> 10)));
      units.push_back(static_cast<uint16_t>(0xDC00 + (cp & 0x3FF)));
    } else {
      units.push_back(static_cast<uint16_t>(cp));
    }
  }
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], static_cast<uint32_t>(units.size()));
  if (!arr) return false;
  if (!units.empty()) memcpy(arr->data(), units.data(), units.size() * 2);
  args[0].ref->fields()[0].ref = arr;
  return true;
}

inline bool strInitBytesRange(VM& vm, Slot* args, Slot*) {
  Object* bytes = args[1].ref;
  int32_t off = args[2].i, len = args[3].i;
  if (!bytes) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > bytes->length) {
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", "offset/length out of range");
  }
  std::vector<uint16_t> units = decodeUtf8(bytes->data() + off, static_cast<uint32_t>(len));
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], static_cast<uint32_t>(units.size()));
  if (!arr) return false;
  if (!units.empty()) memcpy(arr->data(), units.data(), units.size() * 2);
  args[0].ref->fields()[0].ref = arr;
  return true;
}

inline bool strInitBytesRangeCharset(VM& vm, Slot* args, Slot* ret) {
  // Re-uses the charset decoder by building the (bytes, charset) form on the range.
  Object* bytes = args[1].ref;
  int32_t off = args[2].i, len = args[3].i;
  if (!bytes) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > bytes->length) {
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", "offset/length out of range");
  }
  char name[64];
  vm.stringToUtf8(args[4].ref, name, sizeof(name));
  CharsetKind kind = charsetByName(name);
  if (kind == CS_UNKNOWN) return vm.throwNew("java/io/UnsupportedEncodingException", name);
  std::vector<uint16_t> units;
  if (kind == CS_UTF8) {
    units = decodeUtf8(bytes->data() + off, static_cast<uint32_t>(len));
  } else if (kind == CS_UTF16 || kind == CS_UTF16BE || kind == CS_UTF16LE) {
    units = decodeUtf16(bytes->data() + off, static_cast<uint32_t>(len), kind);
  } else {
    for (int32_t i = 0; i < len; i++) {
      uint8_t b = bytes->data()[off + i];
      units.push_back(kind == CS_ASCII && b > 0x7F ? 0xFFFD : b);
    }
  }
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], static_cast<uint32_t>(units.size()));
  if (!arr) return false;
  if (!units.empty()) memcpy(arr->data(), units.data(), units.size() * 2);
  args[0].ref->fields()[0].ref = arr;
  (void)ret;
  return true;
}

inline bool strInitBytesCharset(VM& vm, Slot* args, Slot*) {
  Object* bytes = args[1].ref;
  if (!bytes || !args[2].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  char name[64];
  vm.stringToUtf8(args[2].ref, name, sizeof(name));
  CharsetKind kind = charsetByName(name);
  if (kind == CS_UNKNOWN) return vm.throwNew("java/io/UnsupportedEncodingException", name);
  std::vector<uint16_t> units;
  if (kind == CS_UTF8) {
    units = decodeUtf8(bytes->data(), bytes->length);
  } else if (kind == CS_UTF16 || kind == CS_UTF16BE || kind == CS_UTF16LE) {
    units = decodeUtf16(bytes->data(), bytes->length, kind);
  } else {
    for (uint32_t i = 0; i < bytes->length; i++) {
      uint8_t b = bytes->data()[i];
      units.push_back(kind == CS_ASCII && b > 0x7F ? 0xFFFD : b);
    }
  }
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], static_cast<uint32_t>(units.size()));
  if (!arr) return false;
  if (!units.empty()) memcpy(arr->data(), units.data(), units.size() * 2);
  args[0].ref->fields()[0].ref = arr;
  return true;
}

// Charset-object overloads: the Charset's toString() is its name, which the
// name-based helpers above accept. The argument slot is replaced by the name.
inline bool strCharsetArgToName(VM& vm, Slot* slot) {
  Object* text = nullptr;
  if (!vm.callToString(slot->ref, text)) return false;
  if (!text) return vm.throwNew("java/lang/NullPointerException", nullptr);
  slot->ref = text;
  return true;
}
inline bool strInitBytesCharsetObj(VM& vm, Slot* args, Slot* ret) {
  if (!strCharsetArgToName(vm, &args[2])) return false;
  return strInitBytesCharset(vm, args, ret);
}
inline bool strInitBytesRangeCharsetObj(VM& vm, Slot* args, Slot* ret) {
  if (!strCharsetArgToName(vm, &args[4])) return false;
  return strInitBytesRangeCharset(vm, args, ret);
}
inline bool strGetBytesCharsetObj(VM& vm, Slot* args, Slot* ret) {
  if (!strCharsetArgToName(vm, &args[1])) return false;
  return strGetBytesCharset(vm, args, ret);
}

inline bool strGetBytes(VM& vm, Slot* args, Slot* ret) {
  uint32_t n = strLen(args[0].ref);
  const uint16_t* u = strUnits(args[0].ref);
  std::vector<uint8_t> bytes;
  for (uint32_t i = 0; i < n; i++) {
    uint32_t c = u[i];
    if (c < 0x80) {
      bytes.push_back(static_cast<uint8_t>(c));
    } else if (c < 0x800) {
      bytes.push_back(static_cast<uint8_t>(0xC0 | (c >> 6)));
      bytes.push_back(static_cast<uint8_t>(0x80 | (c & 0x3F)));
    } else {
      bytes.push_back(static_cast<uint8_t>(0xE0 | (c >> 12)));
      bytes.push_back(static_cast<uint8_t>(0x80 | ((c >> 6) & 0x3F)));
      bytes.push_back(static_cast<uint8_t>(0x80 | (c & 0x3F)));
    }
  }
  Object* arr = vm.allocArray(vm.primArray_[T_BYTE], static_cast<uint32_t>(bytes.size()));
  if (!arr) return false;
  if (!bytes.empty()) memcpy(arr->data(), bytes.data(), bytes.size());
  ret[0].ref = arr;
  return true;
}

// Decodes UTF-8 into UTF-16 units. Malformed bytes become U+FFFD.
inline std::vector<uint16_t> decodeUtf8(const uint8_t* p, uint32_t n) {
  std::vector<uint16_t> out;
  uint32_t i = 0;
  while (i < n) {
    uint32_t c = p[i];
    uint32_t cp = 0xFFFD;
    uint32_t extra = 0;
    if (c < 0x80) {
      cp = c;
    } else if ((c & 0xE0) == 0xC0) {
      cp = c & 0x1F;
      extra = 1;
    } else if ((c & 0xF0) == 0xE0) {
      cp = c & 0x0F;
      extra = 2;
    } else if ((c & 0xF8) == 0xF0) {
      cp = c & 0x07;
      extra = 3;
    }
    i++;
    bool ok = true;
    for (uint32_t k = 0; k < extra; k++) {
      if (i >= n || (p[i] & 0xC0) != 0x80) {
        ok = false;
        break;
      }
      cp = (cp << 6) | (p[i] & 0x3F);
      i++;
    }
    if (!ok) cp = 0xFFFD;
    if (cp >= 0x10000) {
      cp -= 0x10000;
      out.push_back(static_cast<uint16_t>(0xD800 + (cp >> 10)));
      out.push_back(static_cast<uint16_t>(0xDC00 + (cp & 0x3FF)));
    } else {
      out.push_back(static_cast<uint16_t>(cp));
    }
  }
  return out;
}

inline bool strInitBytes(VM& vm, Slot* args, Slot*) {
  Object* bytes = args[1].ref;
  if (!bytes) return vm.throwNew("java/lang/NullPointerException", nullptr);
  std::vector<uint16_t> units = decodeUtf8(bytes->data(), bytes->length);
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], static_cast<uint32_t>(units.size()));
  if (!arr) return false;
  if (!units.empty()) memcpy(arr->data(), units.data(), units.size() * 2);
  args[0].ref->fields()[0].ref = arr;
  return true;
}

inline bool strInitCharsRange(VM& vm, Slot* args, Slot*) {
  Object* src = args[1].ref;
  int32_t off = args[2].i, count = args[3].i;
  if (!src) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || count < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(count) > src->length) {
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", "offset/count out of range");
  }
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], static_cast<uint32_t>(count));
  if (!arr) return false;
  memcpy(arr->data(), src->data() + static_cast<size_t>(off) * 2, static_cast<size_t>(count) * 2);
  args[0].ref->fields()[0].ref = arr;
  return true;
}

inline bool strInitBuilder(VM& vm, Slot* args, Slot*) {
  Object* text = nullptr;
  if (!vm.callToString(args[1].ref, text)) return false;
  if (!text) return vm.throwNew("java/lang/NullPointerException", nullptr);
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], strLen(text));
  if (!arr) return false;
  memcpy(arr->data(), strUnits(text), strLen(text) * 2);
  args[0].ref->fields()[0].ref = arr;
  return true;
}

inline bool strValueOfCharArray(VM& vm, Slot* args, Slot* ret) {
  Object* src = args[0].ref;
  if (!src) return vm.throwNew("java/lang/NullPointerException", nullptr);
  return strReturnUnits(vm, reinterpret_cast<const uint16_t*>(src->data()), src->length, ret);
}

inline bool strValueOfCharArrayRange(VM& vm, Slot* args, Slot* ret) {
  Object* src = args[0].ref;
  int32_t off = args[1].i, count = args[2].i;
  if (!src) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || count < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(count) > src->length) {
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", "offset/count out of range");
  }
  return strReturnUnits(vm, reinterpret_cast<const uint16_t*>(src->data()) + off,
                        static_cast<uint32_t>(count), ret);
}

inline bool strValueOfDouble(VM& vm, Slot* args, Slot* ret) {
  char buf[40];
  formatFloating(slotsToDouble(args), false, buf, sizeof(buf));
  Object* s = vm.newString(buf);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

inline bool strValueOfFloat(VM& vm, Slot* args, Slot* ret) {
  char buf[32];
  formatFloating(args[0].f, true, buf, sizeof(buf));
  Object* s = vm.newString(buf);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}


// ---- Object.clone: shallow copy of arrays and instances --------------------
inline bool objClone(VM& vm, Slot* args, Slot* ret) {
  Object* o = args[0].ref;
  if (o->isArray) {
    Object* c = vm.allocArray(o->cls, o->length);
    if (!c) return false;
    memcpy(c->data(), o->data(), static_cast<size_t>(o->length) * elemSize(o->elemType));
    ret[0].ref = c;
    return true;
  }
  Object* c = vm.newInstance(o->cls);
  if (!c) return false;
  memcpy(c->fields(), o->fields(), o->cls->instanceSlots * sizeof(Slot));
  ret[0].ref = c;
  return true;
}

// ---- java.lang.Class (handle: ClassInfo pointer) ----------------------------
inline std::string dottedName(const char* internalName) {
  std::string s(internalName);
  for (char& c : s) {
    if (c == '/') c = '.';
  }
  return s;
}

inline bool classGetName(VM& vm, Slot* args, Slot* ret) {
  Object* s = vm.newString(dottedName(vm.classOfMirror(args[0].ref)->name).c_str());
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

// getPackage(): the package of the class (java.lang.Package.of), null for arrays.
inline bool classGetPackage(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  if (c->name[0] == '[') {
    ret[0].ref = nullptr;
    return true;
  }
  std::string n = c->name;
  size_t slash = n.rfind('/');
  std::string pkg = slash == std::string::npos ? "" : dottedName(n.substr(0, slash).c_str());
  ClassInfo* pc = vm.findClass("java/lang/Package");
  if (!pc || !vm.initClass(pc)) return false;  // initialized first: no class initializer runs with the name unrooted
  Object* s = vm.newString(pkg.c_str());
  if (!s) return false;
  Slot a[1];
  a[0].ref = s;
  return vm.invokeStatic("java/lang/Package", "of", "(Ljava/lang/String;)Ljava/lang/Package;", a, ret);
}
inline bool classToString(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  bool primitive = false;
  for (ClassInfo* p : vm.primitiveClasses_) {
    if (p == c) primitive = true;
  }
  std::string text = primitive ? std::string(c->name)
                               : (c->flags & ACC_INTERFACE ? "interface " : "class ") + dottedName(c->name);
  Object* s = vm.newString(text.c_str());
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

// Class.forName(name): loads the class through the VM's sources.
inline bool classForName(VM& vm, Slot* args, Slot* ret) {
  Object* name = args[0].ref;
  if (!name) return vm.throwNew("java/lang/NullPointerException", nullptr);
  char text[256];
  vm.stringToUtf8(name, text, sizeof(text));
  std::string internal(text);
  for (char& c : internal) {
    if (c == '.') c = '/';
  }
  ClassInfo* c = vm.findClass(internal.c_str());
  if (!c) return vm.throwNew("java/lang/ClassNotFoundException", text);
  Object* m = vm.mirrorOf(c);
  if (!m) return false;
  ret[0].ref = m;
  return true;
}

inline bool classForName3(VM& vm, Slot* args, Slot* ret) {
  return classForName(vm, args, ret);  // the class loader argument is not used
}

// Class.newInstance(): calls the no-argument constructor of a loaded class.
inline bool classNewInstance(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  if (!vm.initClass(c)) return false;
  MethodInfo* ctor = vm.findDeclaredMethod(c, "<init>", "()V");
  if (!ctor) return vm.throwNew("java/lang/InstantiationException", c->name);
  Object* obj = vm.newInstance(c);
  if (!obj) return false;
  Slot* base = vm.stackTop_;
  base[0].ref = obj;  // receiver: a GC root while the constructor runs
  if (!vm.invokeMethod(ctor, base)) return false;
  ret[0].ref = obj;
  return true;
}

// Simple name: the text after the last '/' and '$'; arrays add "[]" per dimension.
inline bool classGetSimpleName(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  std::string name = c->name;
  std::string suffix;
  while (!name.empty() && name[0] == '[') {
    suffix += "[]";
    name = name.substr(1);
  }
  if (!name.empty() && name[0] == 'L' && name.back() == ';') name = name.substr(1, name.size() - 2);
  size_t cut = name.find_last_of("/$");
  if (cut != std::string::npos) name = name.substr(cut + 1);
  std::string text = name + suffix;
  Object* s = vm.newString(text.c_str());
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

inline bool classIsInstance(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  ret[0].i = args[1].ref && vm.isSubclassOf(args[1].ref->cls, c) ? 1 : 0;
  return true;
}
// Class.cast(Object): the object itself when it is an instance of this class.
inline bool classCast(VM& vm, Slot* args, Slot* ret) {
  Object* o = args[1].ref;
  if (o && !vm.isSubclassOf(o->cls, vm.classOfMirror(args[0].ref))) {
    return vm.throwNew("java/lang/ClassCastException", o->cls->name);
  }
  ret[0].ref = o;
  return true;
}
inline bool classIsAssignableFrom(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* self = vm.classOfMirror(args[0].ref);
  ClassInfo* other = vm.classOfMirror(args[1].ref);
  ret[0].i = vm.isSubclassOf(other, self) ? 1 : 0;
  return true;
}
// asSubclass(c): this class, when it is a subclass of c; ClassCastException otherwise.
inline bool classAsSubclass(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* self = vm.classOfMirror(args[0].ref);
  ClassInfo* other = vm.classOfMirror(args[1].ref);
  if (!vm.isSubclassOf(self, other)) return vm.throwNew("java/lang/ClassCastException", self->name);
  ret[0].ref = args[0].ref;
  return true;
}
// isAnnotation(): the ACC_ANNOTATION flag of the class file.
inline bool classIsAnnotation(VM& vm, Slot* args, Slot* ret) {
  ret[0].i = (vm.classOfMirror(args[0].ref)->flags & 0x2000) ? 1 : 0;
  return true;
}
// getModule(): every class is in the unnamed module (java.lang.Module.unnamed).
inline bool classGetModule(VM& vm, Slot*, Slot* ret) {
  return vm.invokeStatic("java/lang/Module", "unnamed", "()Ljava/lang/Module;", nullptr, ret);
}
// getEnclosingMethod(): the VM keeps no EnclosingMethod attributes, so none is reported.
inline bool classNoEnclosingMethod(VM&, Slot*, Slot* ret) {
  ret[0].ref = nullptr;
  return true;
}
// getTypeParameters(): the type variables of the class signature (GenericTypes.typeParameters).
inline bool classTypeParameters(VM& vm, Slot* args, Slot* ret) {
  return vm.invokeStatic("java/lang/reflect/GenericTypes", "typeParameters", "(Ljava/lang/Class;)[Ljava/lang/reflect/TypeVariable;", args, ret);
}
inline bool classIsInterface(VM& vm, Slot* args, Slot* ret) {
  ret[0].i = (vm.classOfMirror(args[0].ref)->flags & ACC_INTERFACE) ? 1 : 0;
  return true;
}
inline bool classIsArray(VM& vm, Slot* args, Slot* ret) {
  ret[0].i = vm.classOfMirror(args[0].ref)->arrayElem != T_NONE ? 1 : 0;
  return true;
}
inline bool classIsPrimitive(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  bool prim = false;
  for (ClassInfo* p : vm.primitiveClasses_) {
    if (p == c) prim = true;
  }
  ret[0].i = prim ? 1 : 0;
  return true;
}
inline bool classGetSuperclass(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  ret[0].ref = (c->super && !(c->flags & ACC_INTERFACE)) ? vm.mirrorOf(c->super) : nullptr;
  return true;
}

// There are no class loader objects: classes come from the VM's sources.
inline bool classGetClassLoader(VM&, Slot*, Slot* ret) {
  ret[0].ref = nullptr;
  return true;
}

#ifdef TJVM_WITH_TZDB
// java.time.zone.TzdbData: the time-zone database, read in place from flash.
inline bool tzdbSize(VM&, Slot*, Slot* ret) {
  ret[0].i = static_cast<int32_t>(ClassLib::kTzdbSize);
  return true;
}
inline bool tzdbRead(VM& vm, Slot* args, Slot* ret) {
  int32_t pos = args[0].i;
  Object* buf = args[1].ref;
  int32_t off = args[2].i, len = args[3].i;
  if (!buf) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > buf->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", nullptr);
  }
  int32_t total = static_cast<int32_t>(ClassLib::kTzdbSize);
  if (pos < 0 || pos >= total) {
    ret[0].i = -1;
    return true;
  }
  int32_t n = len < total - pos ? len : total - pos;
  memcpy(buf->data() + off, ClassLib::kTzdbData + pos, static_cast<size_t>(n));
  ret[0].i = n;
  return true;
}
#endif

// Mirror of a primitive type (int, char, ...), created once per name.
inline Object* primitiveMirror(VM& vm, const char* name) {
  ClassInfo* c = nullptr;
  for (ClassInfo* p : vm.primitiveClasses_) {
    if (strcmp(p->name, name) == 0) c = p;
  }
  if (!c) {
    c = vm.makeShell(name, nullptr, ACC_PUBLIC | ACC_FINAL);
    c->state = CS_INITIALIZED;
    vm.primitiveClasses_.push_back(c);
  }
  Object* mirror = vm.mirrorOf(c);
  if (mirror) vm.pinned_.push_back(mirror);
  return mirror;
}

// Annotation objects of the reflection methods (detail/Annotations.h).
#include "detail/Annotations.h"

// Array class -> element class (null for non-arrays).
inline bool classGetComponentType(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  ret[0].ref = nullptr;
  if (c->arrayElem == T_NONE) return true;
  const char* d = c->name + 1;  // element descriptor
  Object* mirror = nullptr;
  if (d[0] == '[') {
    mirror = vm.mirrorOf(vm.arrayClassFor(d));
  } else if (d[0] == 'L') {
    std::string n(d + 1, strlen(d + 1) - 1);  // drop the trailing ';'
    ClassInfo* e = vm.findClass(n.c_str());
    if (!e) return vm.throwNew("java/lang/NoClassDefFoundError", n.c_str());
    mirror = vm.mirrorOf(e);
  } else {
    static const char codes[] = "IZCJBSFD";
    static const char* names[] = {"int", "boolean", "char", "long", "byte", "short", "float", "double"};
    for (int i = 0; i < 8; i++) {
      if (codes[i] == d[0]) mirror = primitiveMirror(vm, names[i]);
    }
  }
  ret[0].ref = mirror;
  return mirror != nullptr || !vm.hasException();
}

// Assertions are disabled (as in a default JVM run), so assert statements in
// library code cost nothing.
inline bool classAssertionsOff(VM&, Slot*, Slot* ret) {
  ret[0].i = 0;
  return true;
}

// ---- java.lang.Enum (fields: name, ordinal) ---------------------------------
inline bool enumInit(VM&, Slot* args, Slot*) {
  Object* self = args[0].ref;
  self->fields()[0].ref = args[1].ref;
  self->fields()[1].i = args[2].i;
  return true;
}
inline bool enumName(VM&, Slot* args, Slot* ret) {
  ret[0].ref = args[0].ref->fields()[0].ref;
  return true;
}
inline bool enumOrdinal(VM&, Slot* args, Slot* ret) {
  ret[0].i = args[0].ref->fields()[1].i;
  return true;
}
// Enum.compareTo(E): the ordinals of constants of the same enum; the erased signature is (Enum)I.
inline bool enumCompareTo(VM& vm, Slot* args, Slot* ret) {
  Object* self = args[0].ref;
  Object* other = args[1].ref;
  if (!other) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (self->cls != other->cls && self->cls->super != other->cls && other->cls->super != self->cls) {
    return vm.throwNew("java/lang/ClassCastException", other->cls->name);
  }
  ret[0].i = self->fields()[1].i - other->fields()[1].i;
  return true;
}
// Bridge for Comparable<E>.compareTo(Object), which javac emits for enum classes.
inline bool enumCompareToObject(VM& vm, Slot* args, Slot* ret) {
  if (!args[1].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  ClassInfo* c = args[1].ref->cls;
  while (c && strcmp(c->name, "java/lang/Enum") != 0) c = c->super;
  if (!c) return vm.throwNew("java/lang/ClassCastException", args[1].ref->cls->name);
  return enumCompareTo(vm, args, ret);
}
// The enum class of a constant: its class, or its superclass for a constant with a body.
inline bool enumGetDeclaringClass(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = args[0].ref->cls;
  if (c->super && strcmp(c->super->name, "java/lang/Enum") != 0) c = c->super;
  ret[0].ref = vm.mirrorOf(c);
  return true;
}
inline bool sameString(Object* a, Object* b) {
  return strLen(a) == strLen(b) && memcmp(strUnits(a), strUnits(b), strLen(a) * 2) == 0;
}
// Enum.valueOf(Class, String): scans the enum constants (static ACC_ENUM fields).
inline bool enumValueOf(VM& vm, Slot* args, Slot* ret) {
  Object* mirror = args[0].ref;
  Object* name = args[1].ref;
  if (!mirror || !name) return vm.throwNew("java/lang/NullPointerException", "Name is null");
  ClassInfo* target = vm.classOfMirror(mirror);
  if (!vm.initClass(target)) return false;
  const uint16_t kEnumFlag = 0x4000;
  for (FieldInfo* f : target->fields) {
    if (!(f->flags & ACC_STATIC) || !(f->flags & kEnumFlag)) continue;
    Object* constant = target->statics[f->slot].ref;
    if (constant && sameString(constant->fields()[0].ref, name)) {
      ret[0].ref = constant;
      return true;
    }
  }
  char text[256];
  vm.stringToUtf8(name, text, sizeof(text));
  std::string msg = "No enum constant " + dottedName(target->name) + "." + text;
  return vm.throwNew("java/lang/IllegalArgumentException", msg.c_str());
}

// ---- java.lang.Double (static helpers) --------------------------------------
// Double.hashCode(double): the hash of the bits of the value, as Double.hashCode() gives.
inline bool dblHashCode(VM&, Slot* args, Slot* ret) {
  int64_t bits = slotsToLong(args);
  ret[0].i = static_cast<int32_t>(bits ^ static_cast<int64_t>(static_cast<uint64_t>(bits) >> 32));
  return true;
}
inline bool dblDoubleToLongBits(VM&, Slot* args, Slot* ret) {
  double d = slotsToDouble(args);
  int64_t bits;
  if (d != d) {
    bits = 0x7ff8000000000000LL;  // canonical NaN
  } else {
    memcpy(&bits, &d, sizeof(bits));
  }
  longToSlots(bits, ret);
  return true;
}
inline bool dblLongBitsToDouble(VM&, Slot* args, Slot* ret) {
  longToSlots(slotsToLong(args), ret);
  return true;
}
inline bool dblToString(VM& vm, Slot* args, Slot* ret) {
  char buf[40];
  formatFloating(slotsToDouble(args), false, buf, sizeof(buf));
  Object* s = vm.newString(buf);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

// ---- java.lang.Double / Float: bit conversions and parsing (natives) -------------
inline bool dblDoubleToRawLongBits(VM&, Slot* args, Slot* ret) {
  longToSlots(slotsToLong(args), ret);
  return true;
}
inline bool dblParse(VM& vm, Slot* args, Slot* ret) {
  if (!args[0].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  char text[128];
  vm.stringToUtf8(args[0].ref, text, sizeof(text));
  char* end = nullptr;
  const char* begin = text;
  while (*begin == ' ' || *begin == '\t' || *begin == '\n') begin++;
  double v = strtod(begin, &end);
  while (end && (*end == ' ' || *end == '\t' || *end == '\n')) end++;
  if (end == begin || (end && *end != 0)) {
    std::string msg = std::string("For input string: \"") + text + "\"";
    return vm.throwNew("java/lang/NumberFormatException", msg.c_str());
  }
  doubleToSlots(v, ret);
  return true;
}
inline bool fltFloatToIntBits(VM&, Slot* args, Slot* ret) {
  float f = args[0].f;
  if (f != f) {
    ret[0].i = 0x7fc00000;  // canonical NaN
  } else {
    ret[0].u = args[0].u;
  }
  return true;
}
inline bool fltFloatToRawIntBits(VM&, Slot* args, Slot* ret) {
  ret[0].u = args[0].u;
  return true;
}
inline bool fltIntBitsToFloat(VM&, Slot* args, Slot* ret) {
  ret[0].u = args[0].u;
  return true;
}

// ---- java.lang.Runtime --------------------------------------------------------
inline bool rtGetRuntime(VM& vm, Slot*, Slot* ret) {
  Object* r = vm.newInstance(vm.findClass("java/lang/Runtime"));
  if (!r) return false;
  ret[0].ref = r;
  return true;
}
inline bool rtFreeMemory(VM& vm, Slot*, Slot* ret) {
  longToSlots(static_cast<int64_t>(vm.heap().limit()) - static_cast<int64_t>(vm.heap().used()), ret);
  return true;
}
inline bool rtTotalMemory(VM& vm, Slot*, Slot* ret) {
  longToSlots(static_cast<int64_t>(vm.heap().limit()), ret);
  return true;
}
inline bool rtMaxMemory(VM& vm, Slot*, Slot* ret) {
  longToSlots(static_cast<int64_t>(vm.heap().limit()), ret);
  return true;
}
// Shutdown hooks: the threads are kept until runShutdownHooks() (called when the program ends).
inline bool rtAddShutdownHook(VM& vm, Slot* args, Slot*) {
  if (!args[1].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  vm.shutdownHooks_.push_back(args[1].ref);
  return true;
}
inline bool rtRemoveShutdownHook(VM& vm, Slot* args, Slot* ret) {
  ret[0].i = 0;
  for (auto it = vm.shutdownHooks_.begin(); it != vm.shutdownHooks_.end(); ++it) {
    if (*it == args[1].ref) {
      vm.shutdownHooks_.erase(it);
      ret[0].i = 1;
      break;
    }
  }
  return true;
}
inline bool rtProcessors(VM&, Slot*, Slot* ret) {
  ret[0].i = 1;
  return true;
}
inline bool rtGc(VM& vm, Slot*, Slot*) {
  vm.gc();
  return true;
}

// ---- java.security.SecureRandom: the entropy source ----------------------------
// Random bytes from the platform: /dev/urandom on POSIX hosts, esp_fill_random on the ESP32. A sketch on another
// board registers its source with setEntropySource(). Without a source, SecureRandom throws (it never falls back to
// a weak generator).
typedef bool (*EntropyFn)(uint8_t* buf, size_t n);

inline bool defaultEntropy(uint8_t* buf, size_t n) {
#if defined(ESP_PLATFORM) || defined(ESP32)
  esp_fill_random(buf, n);
  return true;
#elif defined(__unix__) || defined(__APPLE__)
  FILE* f = fopen("/dev/urandom", "rb");
  if (!f) return false;
  size_t got = fread(buf, 1, n, f);
  fclose(f);
  return got == n;
#else
  (void)buf;
  (void)n;
  return false;
#endif
}

inline EntropyFn& entropySlot() {
  static EntropyFn fn = defaultEntropy;
  return fn;
}

inline void setEntropySource(EntropyFn fn) { entropySlot() = fn; }

inline bool secEntropy(VM& vm, Slot* args, Slot* ret) {
  Object* arr = args[0].ref;
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  EntropyFn fn = entropySlot();
  ret[0].i = (fn && fn(reinterpret_cast<uint8_t*>(arr->data()), arr->length)) ? 1 : 0;
  return true;
}

// ---- java.net.NetworkSystem: native socket primitives -------------------------
// Java classes (Socket, ServerSocket, InetAddress) call these. The sockets are those of the network backend
// (src/tinyjvm/net/NetBackend.h: BSD sockets, or the Arduino network classes). Errors raise Java exceptions,
// so the Java side only deals with the API of the JDK.
#if defined(TJVM_HAS_SOCKETS) || defined(TJVM_NET_ARDUINO)
inline bool netRaise(VM& vm, const char* cls, const char* what) {
  return vm.throwNew(cls, what);
}

// The backend, or a SocketException when there is none (an Arduino build that registered no backend).
inline net::Backend* netBackend(VM& vm) {
  net::Backend* b = net::backend();
  if (!b) netRaise(vm, "java/net/SocketException", "no network backend (call TinyJVM::net::setBackend)");
  return b;
}

// Copies a Java string into a NUL-terminated buffer; false (with an exception) if it is null.
inline bool netHost(VM& vm, Object* s, char* buf, size_t size) {
  if (!s) return vm.throwNew("java/lang/NullPointerException", nullptr), false;
  vm.stringToUtf8(s, buf, size);
  return true;
}

// Resolves a host name to an IPv4 address in dotted form.
inline bool netResolve(VM& vm, Slot* args, Slot* ret) {
  char host[256];
  if (!netHost(vm, args[0].ref, host, sizeof(host))) return false;
  net::Backend* b = netBackend(vm);
  if (!b) return false;
  char ip[16];
  if (!b->resolve(host, ip, sizeof(ip))) return netRaise(vm, "java/net/UnknownHostException", host);
  Object* s = vm.newString(ip);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

inline bool netConnect(VM& vm, Slot* args, Slot* ret) {
  char host[256];
  if (!netHost(vm, args[0].ref, host, sizeof(host))) return false;
  net::Backend* b = netBackend(vm);
  if (!b) return false;
  int h = b->connect(host, static_cast<uint16_t>(args[1].i));
  if (h == net::kUnknownHost) return netRaise(vm, "java/net/UnknownHostException", host);
  if (h < 0) return netRaise(vm, "java/net/ConnectException", host);
  ret[0].i = h;
  return true;
}

// listen(host, port, backlog): host is an IPv4 address in dotted form; null or "0.0.0.0" is the wildcard address.
inline bool netListen(VM& vm, Slot* args, Slot* ret) {
  char host[64] = "";
  if (args[0].ref) vm.stringToUtf8(args[0].ref, host, sizeof(host));
  net::Backend* b = netBackend(vm);
  if (!b) return false;
  int h = b->listen(host, static_cast<uint16_t>(args[1].i), args[2].i);
  if (h < 0) return netRaise(vm, "java/net/BindException", "cannot bind or listen");
  ret[0].i = h;
  return true;
}

// localAddress(handle): the IPv4 address the socket is bound to, in dotted form.
inline bool netLocalAddress(VM& vm, Slot* args, Slot* ret) {
  net::Backend* b = netBackend(vm);
  if (!b) return false;
  char ip[16];
  if (!b->localAddress(args[0].i, ip, sizeof(ip))) return netRaise(vm, "java/net/SocketException", "getsockname failed");
  Object* s = vm.newString(ip);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

inline bool netLocalPort(VM& vm, Slot* args, Slot* ret) {
  net::Backend* b = netBackend(vm);
  if (!b) return false;
  int port = b->localPort(args[0].i);
  if (port < 0) return netRaise(vm, "java/net/SocketException", "getsockname failed");
  ret[0].i = port;
  return true;
}

inline bool netAccept(VM& vm, Slot* args, Slot* ret) {
  net::Backend* b = netBackend(vm);
  if (!b) return false;
  int h = b->accept(args[0].i);
  if (h < 0) return netRaise(vm, "java/net/SocketException", "accept failed");
  ret[0].i = h;
  return true;
}

// read(handle, byte[] b, off, len): returns the byte count, or -1 at end of stream.
inline bool netRead(VM& vm, Slot* args, Slot* ret) {
  Object* arr = args[1].ref;
  int32_t off = args[2].i, len = args[3].i;
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > arr->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", nullptr);
  }
  if (len == 0) {
    ret[0].i = 0;
    return true;
  }
  net::Backend* b = netBackend(vm);
  if (!b) return false;
  int n = b->read(args[0].i, arr->data() + off, static_cast<size_t>(len));
  if (n == net::kReadError) return netRaise(vm, "java/net/SocketException", "read failed");
  ret[0].i = n == net::kEndOfStream ? -1 : n;
  return true;
}

inline bool netWrite(VM& vm, Slot* args, Slot*) {
  Object* arr = args[1].ref;
  int32_t off = args[2].i, len = args[3].i;
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > arr->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", nullptr);
  }
  net::Backend* b = netBackend(vm);
  if (!b) return false;
  if (b->write(args[0].i, arr->data() + off, static_cast<size_t>(len)) < 0) {
    return netRaise(vm, "java/net/SocketException", "write failed");
  }
  return true;
}

inline bool netClose(VM& vm, Slot* args, Slot*) {
  net::Backend* b = netBackend(vm);
  if (b) b->close(args[0].i);
  return true;
}

// peerAddress(handle): the dotted IPv4 address of the other end of a connected socket.
inline bool netPeerAddress(VM& vm, Slot* args, Slot* ret) {
  net::Backend* b = netBackend(vm);
  if (!b) return false;
  char ip[16];
  if (!b->peerAddress(args[0].i, ip, sizeof(ip))) return netRaise(vm, "java/net/SocketException", "getpeername failed");
  Object* s = vm.newString(ip);
  if (!s) return false;
  ret[0].ref = s;
  return true;
}

// setOption(handle, option, value): applies a socket option where the backend supports it (the Java side keeps
// the value either way).
inline bool netSetOption(VM& vm, Slot* args, Slot*) {
  net::Backend* b = netBackend(vm);
  if (!b) return false;
  b->setOption(args[0].i, args[1].i, args[2].i);
  return true;
}

// ready(handle): whether accept() or read() on the handle would return without waiting. It never blocks.
inline bool netReady(VM& vm, Slot* args, Slot* ret) {
  net::Backend* b = netBackend(vm);
  ret[0].i = (b && b->ready(args[0].i)) ? 1 : 0;  // errors are reported by the next accept or read
  return true;
}
#endif  // TJVM_HAS_SOCKETS || TJVM_NET_ARDUINO

// ---- java.lang.Math (long and double overloads) -------------------------------
inline bool mathAbsLong(VM&, Slot* args, Slot* ret) {
  int64_t v = slotsToLong(args);
  longToSlots(v < 0 ? static_cast<int64_t>(0ull - static_cast<uint64_t>(v)) : v, ret);
  return true;
}
inline bool mathMaxLong(VM&, Slot* args, Slot* ret) {
  int64_t a = slotsToLong(args), b = slotsToLong(args + 2);
  longToSlots(a > b ? a : b, ret);
  return true;
}
// Math.toRadians and toDegrees, as the JDK computes them (the factor first, so the results match).
inline bool mathToRadians(VM&, Slot* args, Slot* ret) {
  doubleToSlots(slotsToDouble(args) * (3.141592653589793 / 180.0), ret);
  return true;
}
inline bool mathToDegrees(VM&, Slot* args, Slot* ret) {
  doubleToSlots(slotsToDouble(args) * (180.0 / 3.141592653589793), ret);
  return true;
}
inline bool mathSin(VM&, Slot* args, Slot* ret) {
  doubleToSlots(std::sin(slotsToDouble(args)), ret);
  return true;
}
inline bool mathCos(VM&, Slot* args, Slot* ret) {
  doubleToSlots(std::cos(slotsToDouble(args)), ret);
  return true;
}
inline bool mathMaxFloat(VM&, Slot* args, Slot* ret) {
  float a = args[0].f, b = args[1].f;
  ret[0].f = a > b ? a : b;
  return true;
}
inline bool mathMinFloat(VM&, Slot* args, Slot* ret) {
  float a = args[0].f, b = args[1].f;
  ret[0].f = a < b ? a : b;
  return true;
}
inline bool mathMaxDouble(VM&, Slot* args, Slot* ret) {
  double a = slotsToDouble(args), b = slotsToDouble(args + 2);
  doubleToSlots(a > b ? a : b, ret);
  return true;
}
inline bool mathMinDouble(VM&, Slot* args, Slot* ret) {
  double a = slotsToDouble(args), b = slotsToDouble(args + 2);
  doubleToSlots(a < b ? a : b, ret);
  return true;
}
inline bool mathMinLong(VM&, Slot* args, Slot* ret) {
  int64_t a = slotsToLong(args), b = slotsToLong(args + 2);
  longToSlots(a < b ? a : b, ret);
  return true;
}
// java.lang.reflect.Array.newInstance(Class componentType, int length)
inline bool arrNewInstance(VM& vm, Slot* args, Slot* ret) {
  Object* mirror = args[0].ref;
  int32_t len = args[1].i;
  if (!mirror) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (len < 0) return vm.throwNew("java/lang/NegativeArraySizeException", nullptr);
  ClassInfo* comp = vm.classOfMirror(mirror);
  std::string desc;
  bool primitive = false;
  for (ClassInfo* p : vm.primitiveClasses_) {
    if (p == comp) primitive = true;
  }
  if (primitive) {
    static const char* names[] = {"int", "char", "boolean", "long", "byte", "short", "float", "double"};
    static const char codes[] = {'I', 'C', 'Z', 'J', 'B', 'S', 'F', 'D'};
    desc = "[";
    for (int i = 0; i < 8; i++) {
      if (strcmp(names[i], comp->name) == 0) desc += codes[i];
    }
  } else if (comp->name[0] == '[') {
    desc = std::string("[") + comp->name;
  } else {
    desc = std::string("[L") + comp->name + ";";
  }
  Object* arr = vm.allocArray(vm.arrayClassFor(desc.c_str()), static_cast<uint32_t>(len));
  if (!arr) return false;
  ret[0].ref = arr;
  return true;
}

inline bool arrGetLength(VM& vm, Slot* args, Slot* ret) {
  Object* arr = args[0].ref;
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (!arr->isArray) return vm.throwNew("java/lang/IllegalArgumentException", "Argument is not an array");
  ret[0].i = static_cast<int32_t>(arr->length);
  return true;
}

// Array.get(array, index) and Array.set(array, index, value): reference elements as they are, primitive elements
// boxed (and unboxed on set), as the JDK does.
inline char primitiveCode(uint8_t t) {
  switch (t) {
    case T_BOOLEAN: return 'Z';
    case T_BYTE: return 'B';
    case T_CHAR: return 'C';
    case T_SHORT: return 'S';
    case T_INT: return 'I';
    case T_LONG: return 'J';
    case T_FLOAT: return 'F';
    default: return 'D';
  }
}
inline bool arrCheckIndex(VM& vm, Object* arr, int32_t idx) {
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (!arr->isArray) return vm.throwNew("java/lang/IllegalArgumentException", "Argument is not an array");
  if (idx < 0 || static_cast<uint32_t>(idx) >= arr->length) {
    char msg[64];
    snprintf(msg, sizeof(msg), "Index %d out of bounds for length %u", static_cast<int>(idx), static_cast<unsigned>(arr->length));
    return vm.throwNew("java/lang/ArrayIndexOutOfBoundsException", msg);
  }
  return true;
}
inline bool arrGet(VM& vm, Slot* args, Slot* ret) {
  Object* arr = args[0].ref;
  if (!arrCheckIndex(vm, arr, args[1].i)) return false;
  uint8_t et = arr->cls->arrayElem;
  if (et == T_REF || et == T_NONE) {
    ret[0].ref = reinterpret_cast<Object**>(arr->data())[args[1].i];
    return true;
  }
  size_t es = elemSize(et);
  Slot src[2];
  memset(src, 0, sizeof(src));
  const uint8_t* p = arr->data() + static_cast<size_t>(args[1].i) * es;
  switch (es) {
    case 1: src[0].i = (et == T_BOOLEAN) ? (*p != 0) : (et == T_BYTE ? static_cast<int8_t>(*p) : *p); break;
    case 2: src[0].i = (et == T_CHAR) ? *reinterpret_cast<const uint16_t*>(p) : static_cast<int16_t>(*reinterpret_cast<const uint16_t*>(p)); break;
    case 4: memcpy(&src[0], p, 4); break;
    default: {  // a 64-bit value: two slots, low word first
      int64_t bits;
      memcpy(&bits, p, 8);
      longToSlots(bits, src);
      break;
    }
  }
  return lambda_detail::convertValue(vm, primitiveCode(et), src, 'L', ret);
}
inline bool arrSet(VM& vm, Slot* args, Slot*) {
  Object* arr = args[0].ref;
  if (!arrCheckIndex(vm, arr, args[1].i)) return false;
  uint8_t et = arr->cls->arrayElem;
  if (et == T_REF || et == T_NONE) {
    reinterpret_cast<Object**>(arr->data())[args[1].i] = args[2].ref;
    return true;
  }
  // The value of the box (its `value` field) is copied as it is.
  Object* boxed = args[2].ref;
  if (!boxed) return vm.throwNew("java/lang/NullPointerException", nullptr);
  FieldInfo* vf = nullptr;
  for (ClassInfo* k = boxed->cls; k && !vf; k = k->super) {
    for (FieldInfo* f : k->fields) {
      if (strcmp(f->name, "value") == 0 && !(f->flags & ACC_STATIC)) vf = f;
    }
  }
  if (!vf) return vm.throwNew("java/lang/ClassCastException", boxed->cls->name);
  Slot out[2];
  memset(out, 0, sizeof(out));
  memcpy(out, boxed->fields() + vf->slot, vf->width * sizeof(Slot));
  size_t es = elemSize(et);
  uint8_t* p = arr->data() + static_cast<size_t>(args[1].i) * es;
  if (es == 1) *p = static_cast<uint8_t>(out[0].i);
  else if (es == 2) *reinterpret_cast<uint16_t*>(p) = static_cast<uint16_t>(out[0].i);
  else if (es == 4) memcpy(p, &out[0], 4);
  else {
    int64_t bits = slotsToLong(out);
    memcpy(p, &bits, 8);
  }
  return true;
}

// java.lang.Primitives.of(name): the Class object for a primitive type name.
inline bool primitiveOf(VM& vm, Slot* args, Slot* ret) {
  Object* name = args[0].ref;
  if (!name) return vm.throwNew("java/lang/NullPointerException", nullptr);
  char text[32];
  vm.stringToUtf8(name, text, sizeof(text));
  ClassInfo* c = nullptr;
  for (ClassInfo* p : vm.primitiveClasses_) {
    if (strcmp(p->name, text) == 0) c = p;
  }
  if (!c) {
    c = vm.makeShell(text, nullptr, ACC_PUBLIC | ACC_FINAL);
    c->state = CS_INITIALIZED;
    vm.primitiveClasses_.push_back(c);
  }
  Object* mirror = vm.mirrorOf(c);
  if (!mirror) return false;
  vm.pinned_.push_back(mirror);  // not in classes_, so it needs its own root
  ret[0].ref = mirror;
  return true;
}

// The adjacent floating-point values (Math.nextUp, nextDown, nextAfter): one step in the
// last place on the bit pattern, with the JDK's special cases for NaN, infinities and zero.
inline double doubleNextUp(double d) {
  if (std::isnan(d) || d == std::numeric_limits<double>::infinity()) return d;
  if (d == 0) return std::numeric_limits<double>::denorm_min();
  uint64_t bits;
  memcpy(&bits, &d, sizeof bits);
  bits = d > 0 ? bits + 1 : bits - 1;
  memcpy(&d, &bits, sizeof d);
  return d;
}
inline double doubleNextDown(double d) {
  if (std::isnan(d) || d == -std::numeric_limits<double>::infinity()) return d;
  if (d == 0) return -std::numeric_limits<double>::denorm_min();
  uint64_t bits;
  memcpy(&bits, &d, sizeof bits);
  bits = d > 0 ? bits - 1 : bits + 1;
  memcpy(&d, &bits, sizeof d);
  return d;
}
inline float floatNextUp(float f) {
  if (std::isnan(f) || f == std::numeric_limits<float>::infinity()) return f;
  if (f == 0) return std::numeric_limits<float>::denorm_min();
  uint32_t bits;
  memcpy(&bits, &f, sizeof bits);
  bits = f > 0 ? bits + 1 : bits - 1;
  memcpy(&f, &bits, sizeof f);
  return f;
}
inline float floatNextDown(float f) {
  if (std::isnan(f) || f == -std::numeric_limits<float>::infinity()) return f;
  if (f == 0) return -std::numeric_limits<float>::denorm_min();
  uint32_t bits;
  memcpy(&bits, &f, sizeof bits);
  bits = f > 0 ? bits - 1 : bits + 1;
  memcpy(&f, &bits, sizeof f);
  return f;
}
inline bool mathNextUpDouble(VM&, Slot* args, Slot* ret) {
  doubleToSlots(doubleNextUp(slotsToDouble(args)), ret);
  return true;
}
inline bool mathNextDownDouble(VM&, Slot* args, Slot* ret) {
  doubleToSlots(doubleNextDown(slotsToDouble(args)), ret);
  return true;
}
inline bool mathNextUpFloat(VM&, Slot* args, Slot* ret) {
  ret[0].f = floatNextUp(args[0].f);
  return true;
}
inline bool mathNextDownFloat(VM&, Slot* args, Slot* ret) {
  ret[0].f = floatNextDown(args[0].f);
  return true;
}
// nextAfter(start, direction): the neighbour of start in the direction of direction.
inline bool mathNextAfterDouble(VM&, Slot* args, Slot* ret) {
  double start = slotsToDouble(args), direction = slotsToDouble(args + 2);
  double r;
  if (std::isnan(start) || std::isnan(direction)) r = std::numeric_limits<double>::quiet_NaN();
  else if (start == direction) r = direction;
  else r = start < direction ? doubleNextUp(start) : doubleNextDown(start);
  doubleToSlots(r, ret);
  return true;
}
inline bool mathNextAfterFloat(VM&, Slot* args, Slot* ret) {
  float start = args[0].f;
  double direction = slotsToDouble(args + 1);
  float r;
  if (std::isnan(start) || std::isnan(direction)) r = std::numeric_limits<float>::quiet_NaN();
  else if (static_cast<double>(start) == direction) r = static_cast<float>(direction);
  else r = start < direction ? floatNextUp(start) : floatNextDown(start);
  ret[0].f = r;
  return true;
}
inline bool mathAbsDouble(VM&, Slot* args, Slot* ret) {
  doubleToSlots(fabs(slotsToDouble(args)), ret);
  return true;
}
inline bool mathLog(VM&, Slot* args, Slot* ret) {
  doubleToSlots(log(slotsToDouble(args)), ret);
  return true;
}
inline bool mathLog10(VM&, Slot* args, Slot* ret) {
  doubleToSlots(log10(slotsToDouble(args)), ret);
  return true;
}

// ---- java.lang.StringBuilder: the additional constructors and methods ---------
inline bool sbInitCapacity(VM& vm, Slot* args, Slot*) {
  int32_t cap = args[1].i;
  if (cap < 0) return vm.throwNew("java/lang/NegativeArraySizeException", nullptr);
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], static_cast<uint32_t>(cap));
  if (!arr) return false;
  args[0].ref->fields()[0].ref = arr;
  args[0].ref->fields()[1].i = 0;
  return true;
}
inline bool sbInitString(VM& vm, Slot* args, Slot*) {
  Object* text = args[1].ref;
  if (!text) return vm.throwNew("java/lang/NullPointerException", nullptr);
  uint32_t n = strLen(text);
  Object* arr = vm.allocArray(vm.primArray_[T_CHAR], n);
  if (!arr) return false;
  memcpy(arr->data(), strUnits(text), n * 2);
  args[0].ref->fields()[0].ref = arr;
  args[0].ref->fields()[1].i = static_cast<int32_t>(n);
  return true;
}
inline bool sbAppendCharArray(VM& vm, Slot* args, Slot* ret) {
  Object* src = args[1].ref;
  if (!src) return vm.throwNew("java/lang/NullPointerException", nullptr);
  appendUnits(vm, args[0].ref, reinterpret_cast<const uint16_t*>(src->data()), src->length);
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbAppendCharRange(VM& vm, Slot* args, Slot* ret) {
  Object* src = args[1].ref;
  int32_t off = args[2].i, count = args[3].i;
  if (!src) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || count < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(count) > src->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", "offset/count out of range");
  }
  appendUnits(vm, args[0].ref, reinterpret_cast<const uint16_t*>(src->data()) + off,
              static_cast<uint32_t>(count));
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbAppendCodePoint(VM& vm, Slot* args, Slot* ret) {
  uint32_t cp = static_cast<uint32_t>(args[1].i);
  if (cp > 0x10FFFF) return vm.throwNew("java/lang/IllegalArgumentException", nullptr);
  if (cp < 0x10000) {
    uint16_t unit = static_cast<uint16_t>(cp);
    appendUnits(vm, args[0].ref, &unit, 1);
  } else {
    uint16_t pair[2] = {static_cast<uint16_t>(0xD800 + ((cp - 0x10000) >> 10)),
                        static_cast<uint16_t>(0xDC00 + ((cp - 0x10000) & 0x3FF))};
    appendUnits(vm, args[0].ref, pair, 2);
  }
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbCharAt(VM& vm, Slot* args, Slot* ret) {
  Object* sb = args[0].ref;
  int32_t idx = args[1].i;
  int32_t count = sb->fields()[1].i;
  if (idx < 0 || idx >= count) {
    char msg[64];
    snprintf(msg, sizeof(msg), "index %d,length %d", static_cast<int>(idx), static_cast<int>(count));
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", msg);
  }
  ret[0].i = reinterpret_cast<const uint16_t*>(sb->fields()[0].ref->data())[idx];
  return true;
}
// Replaces the builder's content, growing the char[] when needed.
inline bool sbSetUnits(VM& vm, Object* sb, const std::vector<uint16_t>& units) {
  uint32_t n = static_cast<uint32_t>(units.size());
  Object* arr = sb->fields()[0].ref;
  if (n > arr->length) {
    arr = vm.allocArray(vm.primArray_[T_CHAR], n);
    if (!arr) return false;
    sb->fields()[0].ref = arr;
  }
  if (n) memcpy(arr->data(), units.data(), n * sizeof(uint16_t));
  sb->fields()[1].i = static_cast<int32_t>(n);
  return true;
}
inline bool sbInsertUnits(VM& vm, Object* sb, int32_t offset, const uint16_t* src, uint32_t n) {
  uint32_t count = static_cast<uint32_t>(sb->fields()[1].i);
  if (offset < 0 || static_cast<uint32_t>(offset) > count) {
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", "offset out of range");
  }
  const uint16_t* cur = reinterpret_cast<const uint16_t*>(sb->fields()[0].ref->data());
  std::vector<uint16_t> units(cur, cur + count);
  units.insert(units.begin() + offset, src, src + n);
  return sbSetUnits(vm, sb, units);
}
inline bool sbInsertCharArray(VM& vm, Slot* args, Slot* ret) {
  Object* src = args[2].ref;
  int32_t off = args[3].i, len = args[4].i;
  if (!src) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > src->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", "offset/len out of range");
  }
  if (!sbInsertUnits(vm, args[0].ref, args[1].i,
                     reinterpret_cast<const uint16_t*>(src->data()) + off, static_cast<uint32_t>(len))) {
    return false;
  }
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbInsertChar(VM& vm, Slot* args, Slot* ret) {
  uint16_t unit = static_cast<uint16_t>(args[2].i);
  if (!sbInsertUnits(vm, args[0].ref, args[1].i, &unit, 1)) return false;
  ret[0].ref = args[0].ref;
  return true;
}
inline bool sbInsertString(VM& vm, Slot* args, Slot* ret) {
  Object* text = args[2].ref;
  bool ok;
  if (text) {
    ok = sbInsertUnits(vm, args[0].ref, args[1].i, strUnits(text), strLen(text));
  } else {
    const uint16_t nul[4] = {'n', 'u', 'l', 'l'};
    ok = sbInsertUnits(vm, args[0].ref, args[1].i, nul, 4);
  }
  if (!ok) return false;
  ret[0].ref = args[0].ref;
  return true;
}
// Current content of a StringBuilder as UTF-16 units.
inline std::vector<uint16_t> sbUnits(Object* sb) {
  uint32_t count = static_cast<uint32_t>(sb->fields()[1].i);
  const uint16_t* cur = reinterpret_cast<const uint16_t*>(sb->fields()[0].ref->data());
  return std::vector<uint16_t>(cur, cur + count);
}

inline bool sbIndexCheck(VM& vm, int64_t idx, int64_t limit) {
  if (idx < 0 || idx >= limit) {
    char msg[96];
    snprintf(msg, sizeof(msg), "index %lld,length %lld", static_cast<long long>(idx),
             static_cast<long long>(limit));
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", msg);
  }
  return true;
}

inline bool sbDeleteCharAt(VM& vm, Slot* args, Slot* ret) {
  Object* sb = args[0].ref;
  if (!sbIndexCheck(vm, args[1].i, sb->fields()[1].i)) return false;
  std::vector<uint16_t> units = sbUnits(sb);
  units.erase(units.begin() + args[1].i);
  if (!sbSetUnits(vm, sb, units)) return false;
  ret[0].ref = sb;
  return true;
}

inline bool sbDelete(VM& vm, Slot* args, Slot* ret) {
  Object* sb = args[0].ref;
  int32_t start = args[1].i, end = args[2].i;
  int32_t count = sb->fields()[1].i;
  if (end > count) end = count;
  if (start < 0 || start > end) {
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", "start/end out of range");
  }
  std::vector<uint16_t> units = sbUnits(sb);
  units.erase(units.begin() + start, units.begin() + end);
  if (!sbSetUnits(vm, sb, units)) return false;
  ret[0].ref = sb;
  return true;
}

inline bool sbSetCharAt(VM& vm, Slot* args, Slot*) {
  Object* sb = args[0].ref;
  if (!sbIndexCheck(vm, args[1].i, sb->fields()[1].i)) return false;
  reinterpret_cast<uint16_t*>(sb->fields()[0].ref->data())[args[1].i] = static_cast<uint16_t>(args[2].i);
  return true;
}

inline bool sbSetLength(VM& vm, Slot* args, Slot*) {
  Object* sb = args[0].ref;
  int32_t len = args[1].i;
  if (len < 0) return vm.throwNew("java/lang/StringIndexOutOfBoundsException", "length < 0");
  std::vector<uint16_t> units = sbUnits(sb);
  units.resize(static_cast<size_t>(len), 0);
  return sbSetUnits(vm, sb, units);
}

inline bool sbIndexOf(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  std::vector<uint16_t> units = sbUnits(args[0].ref);
  ret[0].i = findUnits(units.data(), static_cast<uint32_t>(units.size()), strUnits(args[1].ref),
                       strLen(args[1].ref), 0);
  return true;
}

inline bool sbIndexOfFrom(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  std::vector<uint16_t> units = sbUnits(args[0].ref);
  int32_t from = args[2].i < 0 ? 0 : args[2].i;
  ret[0].i = findUnits(units.data(), static_cast<uint32_t>(units.size()), strUnits(args[1].ref),
                       strLen(args[1].ref), static_cast<uint32_t>(from));
  return true;
}

inline bool sbLastIndexOf(VM& vm, Slot* args, Slot* ret) {
  if (!strRequireNonNull(vm, args[1].ref)) return false;
  std::vector<uint16_t> units = sbUnits(args[0].ref);
  ret[0].i = findLastUnits(units.data(), static_cast<uint32_t>(units.size()), strUnits(args[1].ref),
                           strLen(args[1].ref), static_cast<int64_t>(units.size()));
  return true;
}

inline bool sbSubstring1(VM& vm, Slot* args, Slot* ret) {
  std::vector<uint16_t> units = sbUnits(args[0].ref);
  int32_t b = args[1].i;
  if (b < 0 || static_cast<size_t>(b) > units.size()) return strThrowIndex(vm, "start", b, units.size(), units.size());
  return strReturnUnits(vm, units.data() + b, static_cast<uint32_t>(units.size() - b), ret);
}

// getChars(srcBegin, srcEnd, dst, dstBegin): copies the characters [srcBegin, srcEnd) into dst.
inline bool sbGetChars(VM& vm, Slot* args, Slot*) {
  Object* sb = args[0].ref;
  int32_t b = args[1].i, e = args[2].i, d = args[4].i;
  Object* dst = args[3].ref;
  int32_t count = sb->fields()[1].i;
  if (!dst) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (b < 0 || e > count || b > e || d < 0 || static_cast<uint32_t>(d) + static_cast<uint32_t>(e - b) > dst->length) {
    return vm.throwNew("java/lang/StringIndexOutOfBoundsException", "getChars");
  }
  const uint16_t* src = reinterpret_cast<const uint16_t*>(sb->fields()[0].ref->data());
  memcpy(reinterpret_cast<uint16_t*>(dst->data()) + d, src + b, static_cast<size_t>(e - b) * 2);
  return true;
}
inline bool sbSubstring2(VM& vm, Slot* args, Slot* ret) {
  std::vector<uint16_t> units = sbUnits(args[0].ref);
  int32_t b = args[1].i, e = args[2].i;
  if (b < 0 || e > static_cast<int32_t>(units.size()) || b > e) {
    return strThrowIndex(vm, "start", b, e, units.size());
  }
  return strReturnUnits(vm, units.data() + b, static_cast<uint32_t>(e - b), ret);
}

inline bool sbCapacity(VM&, Slot* args, Slot* ret) {
  ret[0].i = static_cast<int32_t>(args[0].ref->fields()[0].ref->length);
  return true;
}

inline bool sbEnsureCapacity(VM&, Slot*, Slot*) {
  return true;  // capacity grows on demand
}

inline bool sbTrimToSize(VM&, Slot*, Slot*) {
  return true;
}

inline bool sbInsertInt(VM& vm, Slot* args, Slot* ret) {
  char buf[16];
  snprintf(buf, sizeof(buf), "%d", static_cast<int>(args[2].i));
  Object* tmp = vm.newString(buf);
  if (!tmp) return false;
  if (!sbInsertUnits(vm, args[0].ref, args[1].i, strUnits(tmp), strLen(tmp))) return false;
  ret[0].ref = args[0].ref;
  return true;
}

inline bool sbInsertBool(VM& vm, Slot* args, Slot* ret) {
  const char* text = args[2].i ? "true" : "false";
  size_t n = strlen(text);
  uint16_t units[5];
  for (size_t i = 0; i < n; i++) units[i] = static_cast<uint16_t>(text[i]);
  if (!sbInsertUnits(vm, args[0].ref, args[1].i, units, static_cast<uint32_t>(n))) return false;
  ret[0].ref = args[0].ref;
  return true;
}

inline bool sbInsertObject(VM& vm, Slot* args, Slot* ret) {
  Object* text = nullptr;
  if (!vm.callToString(args[2].ref, text)) return false;
  bool ok = text ? sbInsertUnits(vm, args[0].ref, args[1].i, strUnits(text), strLen(text))
                 : sbInsertUnits(vm, args[0].ref, args[1].i, nullptr, 0);
  if (!ok) return false;
  ret[0].ref = args[0].ref;
  return true;
}

inline bool sbReverse(VM&, Slot* args, Slot* ret) {
  Object* sb = args[0].ref;
  uint16_t* units = reinterpret_cast<uint16_t*>(sb->fields()[0].ref->data());
  int32_t count = sb->fields()[1].i;
  for (int32_t i = 0, j = count - 1; i < j; i++, j--) {
    uint16_t t = units[i];
    units[i] = units[j];
    units[j] = t;
  }
  ret[0].ref = sb;
  return true;
}

}  // namespace builtins

// Runs the shutdown hooks one after another, in the order they were added (the JDK runs them concurrently).
// An exception in a hook is dropped, as the JDK does.
void VM::runShutdownHooks() {
  for (size_t i = 0; i < shutdownHooks_.size(); i++) {
    Object* thread = shutdownHooks_[i];
    MethodInfo* run = findVirtual(thread->cls, "run", "()V");
    if (!run) continue;
    Slot* base = stackTop_;
    if (base + 1 > stackEnd_) break;
    base[0].ref = thread;
    stackTop_ = base + 1;
    if (!invokeMethod(run, base)) clearException();
    stackTop_ = base;
  }
  shutdownHooks_.clear();
}

// Attaches the frames of the running thread to a throwable the VM creates (see VM::throwNew).
bool attachStackTraceTo(VM& vm, Object* throwable) { return builtins::attachTraceField(vm, throwable); }

using builtins::primitiveMirror;
using builtins::strLen;
using lambda_detail::convertValue;
using lambda_detail::returnCode;

// ---- java.lang.reflect: Field, Method, Constructor and the Class members that return them ----
// The reflection objects are ordinary objects of the classes in lib/java/lang/reflect,
// with the fields clazz (Class), name, descriptor, modifiers and index. "index" is the
// position of the member in ClassInfo::fields (fields) or ClassInfo::methods (methods
// and constructors).

/**
 * Keeps objects a native has allocated reachable while it allocates more: they are
 * stored on the VM stack above the active frame, which the collector scans. Scopes
 * nest, and the destructor restores the stack top.
 */
struct ReflectRoots {
  VM& vm;
  Slot* base;
  uint32_t count;
  explicit ReflectRoots(VM& v) : vm(v), base(v.stackTop_), count(0) {}
  ~ReflectRoots() { vm.stackTop_ = base; }
  bool add(Object* o) {
    if (!o) return false;
    if (base + count + 1 >= vm.stackEnd_) return false;
    base[count++].ref = o;
    vm.stackTop_ = base + count;
    return true;
  }
};

// The class for a JVM type descriptor ("I", "[J", "Ljava/lang/String;", "V").
inline Object* descriptorMirror(VM& vm, const char* d) {
  if (d[0] == '[') {
    ClassInfo* a = vm.arrayClassFor(d);
    return a ? vm.mirrorOf(a) : nullptr;
  }
  if (d[0] == 'L') {
    std::string n(d + 1, strlen(d + 1) - 1);  // drop the trailing ';'
    ClassInfo* e = vm.findClass(n.c_str());
    return e ? vm.mirrorOf(e) : nullptr;
  }
  static const char codes[] = "VIZCJBSFD";
  static const char* names[] = {"void", "int", "boolean", "char", "long", "byte", "short", "float", "double"};
  for (int i = 0; i < 9; i++) {
    if (codes[i] == d[0]) return primitiveMirror(vm, names[i]);
  }
  return nullptr;
}

// Splits a method descriptor's parameter list into one descriptor per parameter.
inline std::vector<std::string> paramDescriptors(const char* desc) {
  std::vector<std::string> out;
  const char* p = desc + 1;  // skip '('
  while (*p && *p != ')') {
    const char* start = p;
    while (*p == '[') p++;
    if (*p == 'L') {
      const char* semi = strchr(p, ';');
      p = semi ? semi + 1 : p + strlen(p);
    } else {
      p++;
    }
    out.push_back(std::string(start, p - start));
  }
  return out;
}

// The conversion code of a descriptor: the primitive letter, or 'L' for references and arrays.
inline char typeCodeOf(const char* d) { return (d[0] == 'L' || d[0] == '[') ? 'L' : d[0]; }

// Number of slots a value of this descriptor occupies.
inline uint32_t slotCountOf(const std::string& d) {
  return (d[0] == 'J' || d[0] == 'D') ? 2u : 1u;
}

inline std::string javaStringOf(VM& vm, Object* s) {
  if (!s) return std::string();
  std::vector<char> buf(3 * strLen(s) + 1);
  size_t n = vm.stringToUtf8(s, buf.data(), buf.size());
  return std::string(buf.data(), n);
}

// Creates a Field, Method or Constructor object for one member of `owner`.
inline Object* makeMember(VM& vm, const char* kind, ClassInfo* owner, const char* name,
                          const char* desc, uint32_t modifiers, uint32_t index) {
  ClassInfo* cls = vm.findClass(kind);
  if (!cls || !vm.initClass(cls)) return nullptr;
  ReflectRoots roots(vm);
  Object* obj = vm.newInstance(cls);
  if (!obj || !roots.add(obj)) return nullptr;
  Object* mirror = vm.mirrorOf(owner);
  if (!mirror || !roots.add(mirror)) return nullptr;
  Object* nameStr = vm.newString(name);
  if (!nameStr || !roots.add(nameStr)) return nullptr;
  Object* descStr = vm.newString(desc);
  if (!descStr) return nullptr;
  FieldInfo* fClazz = vm.findField(cls, "clazz", "Ljava/lang/Class;");
  FieldInfo* fName = vm.findField(cls, "name", "Ljava/lang/String;");
  FieldInfo* fDesc = vm.findField(cls, "descriptor", "Ljava/lang/String;");
  FieldInfo* fMods = vm.findField(cls, "modifiers", "I");
  FieldInfo* fIndex = vm.findField(cls, "index", "I");
  if (!fClazz || !fName || !fDesc || !fMods || !fIndex) {
    vm.throwNew("java/lang/InternalError", "reflection class layout");
    return nullptr;
  }
  obj->fields()[fClazz->slot].ref = mirror;
  obj->fields()[fName->slot].ref = nameStr;
  obj->fields()[fDesc->slot].ref = descStr;
  obj->fields()[fMods->slot].i = static_cast<int32_t>(modifiers);
  obj->fields()[fIndex->slot].i = static_cast<int32_t>(index);
  return obj;
}

/**
 * One member of a class: a field or a method (constructors are methods named <init>).
 */
struct MemberRef {
  ClassInfo* owner;
  uint32_t index;
  bool isField;
};

inline const char* memberName(const MemberRef& r) {
  return r.isField ? r.owner->fields[r.index]->name : r.owner->methods[r.index]->name;
}
inline const char* memberDesc(const MemberRef& r) {
  return r.isField ? r.owner->fields[r.index]->desc : r.owner->methods[r.index]->desc;
}
inline uint32_t memberFlags(const MemberRef& r) {
  return r.isField ? r.owner->fields[r.index]->flags : r.owner->methods[r.index]->flags;
}

// Appends the members of c that pass `keep`. With `inherited`, the superclasses and
// superinterfaces are searched too; a method found first hides an equal one above it.
template <typename Keep>
inline void collectMembers(ClassInfo* c, bool isField, bool inherited, Keep keep,
                           std::vector<MemberRef>& out, std::vector<std::string>& seen) {
  if (!c) return;
  if (isField) {
    for (uint32_t i = 0; i < c->fields.size(); i++) {
      MemberRef r{c, i, true};
      if (keep(r)) out.push_back(r);
    }
  } else {
    for (uint32_t i = 0; i < c->methods.size(); i++) {
      MethodInfo* m = c->methods[i];
      if (strcmp(m->name, "<clinit>") == 0) continue;
      MemberRef r{c, i, false};
      if (!keep(r)) continue;
      std::string key = std::string(m->name) + m->desc;
      bool hidden = false;
      for (const std::string& s : seen) hidden = hidden || s == key;
      if (hidden) continue;
      seen.push_back(key);
      out.push_back(r);
    }
  }
  if (!inherited) return;
  collectMembers(c->super, isField, true, keep, out, seen);
  for (ClassInfo* i : c->interfaces) collectMembers(i, isField, true, keep, out, seen);
}

// Creates an array of the given class holding one reflection object per member.
inline bool memberArray(VM& vm, const char* arrayDesc, const char* kind,
                        const std::vector<MemberRef>& members, Slot* ret) {
  ReflectRoots roots(vm);
  Object* arr = vm.allocArray(vm.arrayClassFor(arrayDesc), static_cast<uint32_t>(members.size()));
  if (!arr || !roots.add(arr)) return false;
  for (size_t i = 0; i < members.size(); i++) {
    const MemberRef& r = members[i];
    Object* obj = makeMember(vm, kind, r.owner, memberName(r), memberDesc(r), memberFlags(r) & 0x7FFF, r.index);
    if (!obj) return false;
    reinterpret_cast<Object**>(arr->data())[i] = obj;
  }
  ret[0].ref = arr;
  return true;
}

// The first member of `members` whose name and parameter types match; false when none does.
inline bool findMemberByParams(VM& vm, const std::vector<MemberRef>& members, const std::string& name,
                               Object* classes, MemberRef& found) {
  uint32_t given = classes ? classes->length : 0;
  Object** elems = classes ? reinterpret_cast<Object**>(classes->data()) : nullptr;
  for (const MemberRef& r : members) {
    if (name != memberName(r)) continue;
    std::vector<std::string> params = paramDescriptors(memberDesc(r));
    if (params.size() != given) continue;
    bool same = true;
    for (uint32_t i = 0; i < given && same; i++) {
      same = descriptorMirror(vm, params[i].c_str()) == elems[i];
    }
    if (same) {
      found = r;
      return true;
    }
  }
  return false;
}

// Reads the owner and member index stored in a reflection object.
inline bool reflectedMember(VM& vm, Object* self, ClassInfo*& owner, uint32_t& index) {
  FieldInfo* fClazz = vm.findField(self->cls, "clazz", "Ljava/lang/Class;");
  FieldInfo* fIndex = vm.findField(self->cls, "index", "I");
  if (!fClazz || !fIndex) return vm.throwNew("java/lang/InternalError", "reflection object layout");
  owner = vm.classOfMirror(self->fields()[fClazz->slot].ref);
  index = static_cast<uint32_t>(self->fields()[fIndex->slot].i);
  return true;
}

// Converts reflection arguments (boxed when primitive) to the slots of the parameters.
// The values go to a C++ buffer, because unboxing calls Java code.
inline bool convertArguments(VM& vm, const std::vector<std::string>& params, Object* argArray,
                             std::vector<Slot>& out) {
  uint32_t given = argArray ? argArray->length : 0;
  if (given != params.size()) {
    return vm.throwNew("java/lang/IllegalArgumentException", "wrong number of arguments");
  }
  uint32_t total = 0;
  for (const std::string& p : params) total += slotCountOf(p);
  out.assign(total + 2, Slot());
  Object** elems = argArray ? reinterpret_cast<Object**>(argArray->data()) : nullptr;
  uint32_t off = 0;
  for (size_t i = 0; i < params.size(); i++) {
    Slot src;
    src.ref = elems[i];
    char code = typeCodeOf(params[i].c_str());
    if (!convertValue(vm, 'L', &src, code, &out[off])) return false;
    off += slotCountOf(params[i]);
  }
  return true;
}

// Stores a Java exception in the Throwable[] argument and clears it from the VM.
inline void reportTarget(VM& vm, Object* thrownArr) {
  Object* ex = vm.pendingException();
  vm.clearException();
  if (thrownArr && thrownArr->length > 0) reinterpret_cast<Object**>(thrownArr->data())[0] = ex;
}

inline bool classGetDeclaredFields(VM& vm, Slot* args, Slot* ret) {
  std::vector<MemberRef> members;
  std::vector<std::string> seen;
  collectMembers(vm.classOfMirror(args[0].ref), true, false, [](const MemberRef&) { return true; },
                 members, seen);
  return memberArray(vm, "[Ljava/lang/reflect/Field;", "java/lang/reflect/Field", members, ret);
}
inline bool classGetFields(VM& vm, Slot* args, Slot* ret) {
  std::vector<MemberRef> members;
  std::vector<std::string> seen;
  collectMembers(vm.classOfMirror(args[0].ref), true, true,
                 [](const MemberRef& r) { return (r.owner->fields[r.index]->flags & ACC_PUBLIC) != 0; },
                 members, seen);
  return memberArray(vm, "[Ljava/lang/reflect/Field;", "java/lang/reflect/Field", members, ret);
}
inline bool classGetDeclaredField(VM& vm, Slot* args, Slot* ret) {
  std::string name = javaStringOf(vm, args[1].ref);
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  for (uint32_t i = 0; i < c->fields.size(); i++) {
    if (name == c->fields[i]->name) {
      Object* f = makeMember(vm, "java/lang/reflect/Field", c, c->fields[i]->name, c->fields[i]->desc,
                             c->fields[i]->flags & 0x7FFF, i);
      if (!f) return false;
      ret[0].ref = f;
      return true;
    }
  }
  return vm.throwNew("java/lang/NoSuchFieldException", name.c_str());
}
inline bool classGetField(VM& vm, Slot* args, Slot* ret) {
  std::string name = javaStringOf(vm, args[1].ref);
  std::vector<MemberRef> members;
  std::vector<std::string> seen;
  collectMembers(vm.classOfMirror(args[0].ref), true, true,
                 [](const MemberRef& r) { return (r.owner->fields[r.index]->flags & ACC_PUBLIC) != 0; },
                 members, seen);
  for (const MemberRef& r : members) {
    if (name == memberName(r)) {
      Object* f = makeMember(vm, "java/lang/reflect/Field", r.owner, memberName(r), memberDesc(r),
                             memberFlags(r) & 0x7FFF, r.index);
      if (!f) return false;
      ret[0].ref = f;
      return true;
    }
  }
  return vm.throwNew("java/lang/NoSuchFieldException", name.c_str());
}

inline bool classGetDeclaredMethods(VM& vm, Slot* args, Slot* ret) {
  std::vector<MemberRef> members;
  std::vector<std::string> seen;
  collectMembers(vm.classOfMirror(args[0].ref), false, false,
                 [](const MemberRef& r) { return strcmp(r.owner->methods[r.index]->name, "<init>") != 0; },
                 members, seen);
  return memberArray(vm, "[Ljava/lang/reflect/Method;", "java/lang/reflect/Method", members, ret);
}
inline bool classGetMethods(VM& vm, Slot* args, Slot* ret) {
  std::vector<MemberRef> members;
  std::vector<std::string> seen;
  collectMembers(vm.classOfMirror(args[0].ref), false, true,
                 [](const MemberRef& r) {
                   MethodInfo* m = r.owner->methods[r.index];
                   return (m->flags & ACC_PUBLIC) != 0 && strcmp(m->name, "<init>") != 0;
                 },
                 members, seen);
  return memberArray(vm, "[Ljava/lang/reflect/Method;", "java/lang/reflect/Method", members, ret);
}
// Finds a method (or constructor, when `constructor`) by parameter types. `nameArg` is the
// String argument (-1 for constructors) and `classesArg` the Class[] argument.
inline bool lookupMethod(VM& vm, Slot* args, Slot* ret, int nameArg, int classesArg, bool inherited,
                         bool publicOnly) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  bool constructor = nameArg < 0;
  std::string name = constructor ? "<init>" : javaStringOf(vm, args[nameArg].ref);
  Object* classes = args[classesArg].ref;
  auto keep = [publicOnly](const MemberRef& r) {
    return !publicOnly || (r.owner->methods[r.index]->flags & ACC_PUBLIC) != 0;
  };
  std::vector<MemberRef> members;
  std::vector<std::string> seen;
  collectMembers(c, false, inherited, keep, members, seen);
  MemberRef found{nullptr, 0, false};
  if (!findMemberByParams(vm, members, name, classes, found)) {
    if (constructor) return vm.throwNew("java/lang/NoSuchMethodException", c->name);
    return vm.throwNew("java/lang/NoSuchMethodException", name.c_str());
  }
  Object* obj = makeMember(vm, constructor ? "java/lang/reflect/Constructor" : "java/lang/reflect/Method",
                           found.owner, memberName(found), memberDesc(found), memberFlags(found) & 0x1FFF,
                           found.index);
  if (!obj) return false;
  ret[0].ref = obj;
  return true;
}
inline bool classGetDeclaredMethod(VM& vm, Slot* args, Slot* ret) {
  return lookupMethod(vm, args, ret, 1, 2, false, false);
}
inline bool classGetMethod(VM& vm, Slot* args, Slot* ret) {
  return lookupMethod(vm, args, ret, 1, 2, true, true);
}
inline bool classGetDeclaredConstructors(VM& vm, Slot* args, Slot* ret) {
  std::vector<MemberRef> members;
  std::vector<std::string> seen;
  collectMembers(vm.classOfMirror(args[0].ref), false, false,
                 [](const MemberRef& r) { return strcmp(r.owner->methods[r.index]->name, "<init>") == 0; },
                 members, seen);
  return memberArray(vm, "[Ljava/lang/reflect/Constructor;", "java/lang/reflect/Constructor", members, ret);
}
inline bool classGetConstructors(VM& vm, Slot* args, Slot* ret) {
  std::vector<MemberRef> members;
  std::vector<std::string> seen;
  collectMembers(vm.classOfMirror(args[0].ref), false, false,
                 [](const MemberRef& r) {
                   MethodInfo* m = r.owner->methods[r.index];
                   return strcmp(m->name, "<init>") == 0 && (m->flags & ACC_PUBLIC) != 0;
                 },
                 members, seen);
  return memberArray(vm, "[Ljava/lang/reflect/Constructor;", "java/lang/reflect/Constructor", members, ret);
}
inline bool classGetDeclaredConstructor(VM& vm, Slot* args, Slot* ret) {
  return lookupMethod(vm, args, ret, -1, 1, false, false);
}
inline bool classGetConstructor(VM& vm, Slot* args, Slot* ret) {
  return lookupMethod(vm, args, ret, -1, 1, false, true);
}
// The part of a binary class name after the last '$', or "" when there is none.
inline const char* nestedSuffix(const char* name) {
  const char* d = strrchr(name, '$');
  return d ? d + 1 : "";
}
inline bool classIsAnonymous(VM& vm, Slot* args, Slot* ret) {
  const char* suffix = nestedSuffix(vm.classOfMirror(args[0].ref)->name);
  bool digits = *suffix != 0;
  for (const char* p = suffix; *p; p++) digits = digits && *p >= '0' && *p <= '9';
  ret[0].i = digits ? 1 : 0;
  return true;
}
inline bool classIsMember(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  const char* suffix = nestedSuffix(c->name);
  bool anonymous = *suffix != 0;
  for (const char* p = suffix; *p && anonymous; p++) anonymous = *p >= '0' && *p <= '9';
  ret[0].i = (strchr(c->name, '$') && !anonymous) ? 1 : 0;
  return true;
}
inline bool classIsEnum(VM& vm, Slot* args, Slot* ret) {
  ret[0].i = (vm.classOfMirror(args[0].ref)->flags & 0x4000) ? 1 : 0;  // ACC_ENUM
  return true;
}
inline bool classIsSynthetic(VM& vm, Slot* args, Slot* ret) {
  ret[0].i = (vm.classOfMirror(args[0].ref)->flags & 0x1000) ? 1 : 0;  // ACC_SYNTHETIC
  return true;
}
// Enum.values() of an enum class, or null for other classes.
inline bool classGetEnumConstants(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  ret[0].ref = nullptr;
  if (!(c->flags & 0x4000)) return true;  // not an enum
  if (!vm.initClass(c)) return false;
  std::string desc = std::string("()[L") + c->name + ";";
  MethodInfo* values = vm.findDeclaredMethod(c, "values", desc.c_str());
  if (!values) return true;
  Slot* base = vm.stackTop_;
  if (!vm.invokeMethod(values, base)) return false;
  ret[0].ref = base[0].ref;
  return true;
}
// The Class objects of the superinterfaces, as an array.
inline bool classGetInterfaces(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  ReflectRoots roots(vm);
  Object* arr = vm.allocArray(vm.arrayClassFor("[Ljava/lang/Class;"), static_cast<uint32_t>(c->interfaces.size()));
  if (!arr || !roots.add(arr)) return false;
  for (size_t i = 0; i < c->interfaces.size(); i++) {
    reinterpret_cast<Object**>(arr->data())[i] = vm.mirrorOf(c->interfaces[i]);
  }
  ret[0].ref = arr;
  return true;
}
// The body of an interface method that every implementing class overrides: never run by dispatch.
inline bool abstractElementCall(VM& vm, Slot*, Slot*) {
  return vm.throwNew("java/lang/AbstractMethodError", nullptr);
}
// Type.getTypeName() for a type that is not a Class (Class has its own): its toString().
inline bool typeGetTypeName(VM& vm, Slot* args, Slot* ret) {
  Object* text = nullptr;
  if (!vm.callToString(args[0].ref, text)) return false;
  ret[0].ref = text;
  return true;
}
// addSuppressed(t): appended to the suppressed field (an array), as try-with-resources does.
inline bool throwableAddSuppressed(VM& vm, Slot* args, Slot* ret) {
  (void)ret;
  Object* self = args[0].ref;
  Object* t = args[1].ref;
  if (!t) return vm.throwNew("java/lang/NullPointerException", "Cannot suppress a null exception.");
  if (t == self) return vm.throwNew("java/lang/IllegalArgumentException", "Self-suppression not permitted");
  FieldInfo* f = vm.findField(self->cls, "suppressed", "[Ljava/lang/Throwable;");
  if (!f) return true;
  Object* old = self->fields()[f->slot].ref;
  uint32_t n = old ? old->length : 0;
  Object* grown = vm.allocArray(vm.arrayClassFor("[Ljava/lang/Throwable;"), n + 1);
  if (!grown) return false;
  // The arrays are read after the allocation: the collector may have moved nothing (it does not), so refetch.
  old = self->fields()[f->slot].ref;
  for (uint32_t i = 0; i < n; i++) reinterpret_cast<Object**>(grown->data())[i] = reinterpret_cast<Object**>(old->data())[i];
  reinterpret_cast<Object**>(grown->data())[n] = t;
  self->fields()[f->slot].ref = grown;
  return true;
}
// getSuppressed(): a copy of the suppressed exceptions.
inline bool throwableGetSuppressed(VM& vm, Slot* args, Slot* ret) {
  FieldInfo* f = vm.findField(args[0].ref->cls, "suppressed", "[Ljava/lang/Throwable;");
  Object* old = f ? args[0].ref->fields()[f->slot].ref : nullptr;
  uint32_t n = old ? old->length : 0;
  Object* out = vm.allocArray(vm.arrayClassFor("[Ljava/lang/Throwable;"), n);
  if (!out) return false;
  old = f ? args[0].ref->fields()[f->slot].ref : nullptr;
  for (uint32_t i = 0; i < n; i++) reinterpret_cast<Object**>(out->data())[i] = reinterpret_cast<Object**>(old->data())[i];
  ret[0].ref = out;
  return true;
}
// initCause(c): sets the cause once (IllegalStateException if it was set, as in the JDK).
inline bool throwableInitCause(VM& vm, Slot* args, Slot* ret) {
  Object* self = args[0].ref;
  if (self->fields()[1].ref != nullptr || self->fields()[1].ref == self) {
    return vm.throwNew("java/lang/IllegalStateException", "Can't overwrite cause");
  }
  if (args[1].ref == self) return vm.throwNew("java/lang/IllegalArgumentException", "Self-causation not permitted");
  self->fields()[1].ref = args[1].ref;
  ret[0].ref = self;
  return true;
}
// getLocalizedMessage(): getMessage() (a subclass may override it).
inline bool throwableGetLocalizedMessage(VM& vm, Slot* args, Slot* ret) {
  MethodInfo* m = vm.findVirtual(args[0].ref->cls, "getMessage", "()Ljava/lang/String;");
  if (!m) return vm.throwNew("java/lang/AbstractMethodError", "getMessage");
  Slot base[1];
  base[0] = args[0];
  if (!vm.invokeMethod(m, base)) return false;
  ret[0] = base[0];
  return true;
}
// Class.getResource / getResourceAsStream: java/lang/ClassResources resolves the name against the package.
inline bool classGetResource(VM& vm, Slot* args, Slot* ret) {
  return vm.invokeStatic("java/lang/ClassResources", "resource", "(Ljava/lang/Class;Ljava/lang/String;)Ljava/net/URL;", args, ret);
}
inline bool classGetResourceAsStream(VM& vm, Slot* args, Slot* ret) {
  return vm.invokeStatic("java/lang/ClassResources", "stream", "(Ljava/lang/Class;Ljava/lang/String;)Ljava/io/InputStream;", args, ret);
}
// Generic types: java/lang/reflect/GenericTypes reads the Signature attributes (the VM keeps them).
inline bool classGetGenericInterfaces(VM& vm, Slot* args, Slot* ret) {
  return vm.invokeStatic("java/lang/reflect/GenericTypes", "interfaces", "(Ljava/lang/Class;)[Ljava/lang/reflect/Type;",
                         args, ret);
}
// The Signature attribute of a class (GenericTypes.classSignature), or null.
inline bool genericClassSignature(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  ret[0].ref = nullptr;
  if (!c->signature) return true;
  Object* text = vm.newString(c->signature->c_str());
  if (!text) return false;
  ret[0].ref = text;
  return true;
}
// Generic signatures are not read: the generic supertypes are the plain ones.
inline bool classGetGenericSuperclass(VM& vm, Slot* args, Slot* ret) {
  return vm.invokeStatic("java/lang/reflect/GenericTypes", "superclass", "(Ljava/lang/Class;)Ljava/lang/reflect/Type;",
                         args, ret);
}
inline bool classNoEnclosing(VM&, Slot*, Slot* ret) {
  ret[0].ref = nullptr;
  return true;
}
inline bool classNoEnclosingFalse(VM&, Slot*, Slot* ret) {
  ret[0].i = 0;
  return true;
}
inline bool classGetModifiers(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  // A nested class has its modifiers (static, private, protected) in the InnerClasses attribute.
  ret[0].i = (c->hasInnerFlags ? c->innerFlags : c->flags) & 0x7FFF;
  return true;
}

// AccessibleObject.typeOf(String): the class for a type descriptor.
inline bool reflectTypeOf(VM& vm, Slot* args, Slot* ret) {
  std::string desc = javaStringOf(vm, args[0].ref);
  Object* mirror = descriptorMirror(vm, desc.c_str());
  if (!mirror) return vm.throwNew("java/lang/NoClassDefFoundError", desc.c_str());
  ret[0].ref = mirror;
  return true;
}

// Field.get0(Object): the value of the field, boxed when primitive.
inline bool reflectFieldGet(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* owner = nullptr;
  uint32_t index = 0;
  if (!reflectedMember(vm, args[0].ref, owner, index)) return false;
  FieldInfo* f = owner->fields[index];
  Slot* src;
  if (f->flags & ACC_STATIC) {
    if (!vm.initClass(owner)) return false;
    src = &owner->statics[f->slot];
  } else {
    Object* target = args[1].ref;
    if (!target) return vm.throwNew("java/lang/NullPointerException", nullptr);
    if (!vm.isSubclassOf(target->cls, owner)) {
      return vm.throwNew("java/lang/IllegalArgumentException", "object is not an instance of declaring class");
    }
    src = &target->fields()[f->slot];
  }
  return convertValue(vm, typeCodeOf(f->desc), src, 'L', ret);
}

// Field.set0(Object, Object): stores the value, unboxed when the field is primitive.
inline bool reflectFieldSet(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* owner = nullptr;
  uint32_t index = 0;
  if (!reflectedMember(vm, args[0].ref, owner, index)) return false;
  FieldInfo* f = owner->fields[index];
  Object* target = args[1].ref;
  Slot value[2];
  if (!convertValue(vm, 'L', &args[2], typeCodeOf(f->desc), value)) return false;
  Slot* dst;
  if (f->flags & ACC_STATIC) {
    if (!vm.initClass(owner)) return false;
    dst = &owner->statics[f->slot];
  } else {
    if (!target) return vm.throwNew("java/lang/NullPointerException", nullptr);
    if (!vm.isSubclassOf(target->cls, owner)) {
      return vm.throwNew("java/lang/IllegalArgumentException", "object is not an instance of declaring class");
    }
    dst = &target->fields()[f->slot];
  }
  for (uint32_t w = 0; w < f->width; w++) dst[w] = value[w];
  ret[0].ref = nullptr;
  return true;
}

// Method.invoke0(Object, Object[], Throwable[]): calls the method. An exception thrown
// by the method is stored in the Throwable[] and returned as a normal result.
inline bool reflectInvoke(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* owner = nullptr;
  uint32_t index = 0;
  if (!reflectedMember(vm, args[0].ref, owner, index)) return false;
  MethodInfo* m = owner->methods[index];
  Object* target = args[1].ref;
  Object* argArray = args[2].ref;
  Object* thrownArr = args[3].ref;
  bool isStatic = (m->flags & ACC_STATIC) != 0;
  if (!isStatic && !target) return vm.throwNew("java/lang/NullPointerException", nullptr);
  std::vector<std::string> params = paramDescriptors(m->desc);
  std::vector<Slot> values;
  if (!convertArguments(vm, params, argArray, values)) return false;
  MethodInfo* callee = m;
  if (!isStatic) {
    if (!vm.isSubclassOf(target->cls, owner)) {
      return vm.throwNew("java/lang/IllegalArgumentException", "object is not an instance of declaring class");
    }
    if (!(m->flags & ACC_PRIVATE)) {
      if (MethodInfo* v = vm.findVirtual(target->cls, m->name, m->desc)) callee = v;
    }
  } else if (!vm.initClass(owner)) {
    return false;
  }
  uint32_t total = 0;
  for (const std::string& p : params) total += slotCountOf(p);
  uint32_t recv = isStatic ? 0 : 1;
  Slot* base = vm.stackTop_;
  if (base + recv + total + 8 > vm.stackEnd_) return vm.throwNew("java/lang/StackOverflowError", nullptr);
  if (!isStatic) base[0].ref = target;
  for (uint32_t k = 0; k < total; k++) base[recv + k] = values[k];
  if (!vm.invokeMethod(callee, base)) {
    if (!vm.hasException()) return false;
    reportTarget(vm, thrownArr);
    ret[0].ref = nullptr;
    return true;
  }
  char rc = returnCode(m->desc);
  if (rc == 'V') {
    ret[0].ref = nullptr;
    return true;
  }
  Slot result[2] = {base[0], base[1]};
  return convertValue(vm, rc, result, 'L', ret);
}

// Constructor.newInstance0(Object[], Throwable[]): creates an instance and runs the constructor.
inline bool reflectNewInstance(VM& vm, Slot* args, Slot* ret) {
  ClassInfo* owner = nullptr;
  uint32_t index = 0;
  if (!reflectedMember(vm, args[0].ref, owner, index)) return false;
  MethodInfo* ctor = owner->methods[index];
  Object* argArray = args[1].ref;
  Object* thrownArr = args[2].ref;
  if (owner->flags & ACC_ABSTRACT) return vm.throwNew("java/lang/InstantiationException", owner->name);
  std::vector<std::string> params = paramDescriptors(ctor->desc);
  std::vector<Slot> values;
  if (!convertArguments(vm, params, argArray, values)) return false;
  if (!vm.initClass(owner)) return false;
  Object* obj = vm.newInstance(owner);
  if (!obj) return false;
  uint32_t total = 0;
  for (const std::string& p : params) total += slotCountOf(p);
  Slot* base = vm.stackTop_;
  if (base + total + 9 > vm.stackEnd_) return vm.throwNew("java/lang/StackOverflowError", nullptr);
  base[0].ref = obj;  // the receiver is a root while the constructor runs
  for (uint32_t k = 0; k < total; k++) base[1 + k] = values[k];
  if (!vm.invokeMethod(ctor, base)) {
    if (!vm.hasException()) return false;
    reportTarget(vm, thrownArr);
    ret[0].ref = nullptr;
    return true;
  }
  ret[0].ref = obj;
  return true;
}

// ---- java.lang.Object: monitors (wait, notify) -----------------------------------
inline bool objOwnsMonitor(VM& vm, Object* o) {
  MonitorRecord* r = vm.findMonitor(o);
  return r && r->owner == vm.current_;
}
inline bool objWaitCommon(VM& vm, Object* o, int64_t ms) {
  if (!o) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (ms < 0) return vm.throwNew("java/lang/IllegalArgumentException", "timeout value is negative");
  if (!objOwnsMonitor(vm, o)) {
    return vm.throwNew("java/lang/IllegalMonitorStateException", "current thread is not owner");
  }
  JavaThread* cur = vm.current_;
  if (cur->interrupted) {
    cur->interrupted = false;
    return vm.throwNew("java/lang/InterruptedException", nullptr);
  }
  // Release the lock completely; the thread reacquires it (with the same count) when it
  // is notified or times out.
  cur->reacquire = vm.monitorRelease(o);
  cur->waitObj = o;
  cur->state = ThreadState::Waiting;
  cur->timed = ms > 0;
  cur->wakeAt = static_cast<uint64_t>(vm.millis()) + static_cast<uint64_t>(ms);
  cur->blockRequested = true;
  return true;
}
inline bool objWait(VM& vm, Slot* args, Slot*) { return objWaitCommon(vm, args[0].ref, 0); }
inline bool objWaitTimed(VM& vm, Slot* args, Slot*) {
  return objWaitCommon(vm, args[0].ref, slotsToLong(args + 1));
}
inline bool objNotifyCommon(VM& vm, Object* o, bool all) {
  if (!o) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (!objOwnsMonitor(vm, o)) {
    return vm.throwNew("java/lang/IllegalMonitorStateException", "current thread is not owner");
  }
  for (JavaThread* t : vm.threads_) {
    if (t->state == ThreadState::Waiting && t->waitObj == o) {
      t->state = ThreadState::BlockedMonitor;  // reacquires the lock before it continues
      t->timed = false;
      if (!all) break;
    }
  }
  return true;
}
inline bool objNotify(VM& vm, Slot* args, Slot*) { return objNotifyCommon(vm, args[0].ref, false); }
inline bool objNotifyAll(VM& vm, Slot* args, Slot*) { return objNotifyCommon(vm, args[0].ref, true); }

// ---- java.lang.Thread: green threads (see detail/Threads.h) -----------------------
inline bool threadStart0(VM& vm, Slot* args, Slot*) {
  Object* self = args[0].ref;
  if (vm.threadOf(self)) return vm.throwNew("java/lang/IllegalThreadStateException", nullptr);
  if (!vm.createThread(self)) return vm.throwNew("java/lang/OutOfMemoryError", "thread stack");
  return true;
}
// static Thread current0(): the running thread's object, null until one is bound.
inline bool threadCurrent0(VM& vm, Slot*, Slot* ret) {
  ret[0].ref = vm.current_->threadObj;
  return true;
}
// static void bindMain0(Thread t): the object of the main thread.
inline bool threadBindMain0(VM& vm, Slot* args, Slot*) {
  vm.main_->threadObj = args[0].ref;
  return true;
}
// static void sleep(long millis)
inline bool threadSleep(VM& vm, Slot* args, Slot*) {
  int64_t ms = slotsToLong(args);
  if (ms < 0) return vm.throwNew("java/lang/IllegalArgumentException", "timeout value is negative");
  JavaThread* cur = vm.current_;
  if (cur->interrupted) {
    cur->interrupted = false;
    return vm.throwNew("java/lang/InterruptedException", "sleep interrupted");
  }
  if (ms == 0) {
    cur->yieldRequested = true;
    return true;
  }
  cur->state = ThreadState::Sleeping;
  cur->timed = true;
  cur->wakeAt = static_cast<uint64_t>(vm.millis()) + static_cast<uint64_t>(ms);
  cur->blockRequested = true;
  return true;
}
// static void yield()
inline bool threadYield(VM& vm, Slot*, Slot*) {
  vm.current_->yieldRequested = true;
  return true;
}
// void join0(long millis): waits until the thread has finished.
inline bool threadJoin0(VM& vm, Slot* args, Slot*) {
  int64_t ms = slotsToLong(args + 1);
  if (ms < 0) return vm.throwNew("java/lang/IllegalArgumentException", "timeout value is negative");
  JavaThread* cur = vm.current_;
  if (cur->interrupted) {
    cur->interrupted = false;
    return vm.throwNew("java/lang/InterruptedException", nullptr);
  }
  // A finished thread is removed from the thread list, so a listed thread is alive.
  JavaThread* target = vm.threadOf(args[0].ref);
  if (!target) return true;
  cur->state = ThreadState::Joining;
  cur->joinId = target->id;
  cur->timed = ms > 0;
  cur->wakeAt = static_cast<uint64_t>(vm.millis()) + static_cast<uint64_t>(ms);
  cur->blockRequested = true;
  return true;
}
inline bool threadIsAlive0(VM& vm, Slot* args, Slot* ret) {
  JavaThread* t = vm.threadOf(args[0].ref);
  ret[0].i = t ? 1 : 0;
  return true;
}
inline bool threadInterrupt0(VM& vm, Slot* args, Slot*) {
  JavaThread* t = vm.threadOf(args[0].ref);
  if (!t) return true;
  t->interrupted = true;
  // A thread blocked in sleep, wait or join is woken to raise InterruptedException.
  if (t->state == ThreadState::Sleeping || t->state == ThreadState::Joining) {
    t->state = ThreadState::Runnable;
    t->timed = false;
    t->joinId = 0;
    t->throwOnResume = true;
  } else if (t->state == ThreadState::Waiting) {
    t->state = ThreadState::BlockedMonitor;  // reacquires the lock, then raises
    t->timed = false;
    t->throwOnResume = true;
  }
  return true;
}
// boolean isInterrupted0(boolean clear)
inline bool threadIsInterrupted0(VM& vm, Slot* args, Slot* ret) {
  JavaThread* t = vm.threadOf(args[0].ref);
  bool flag = t && t->interrupted;
  if (t && args[1].i != 0) t->interrupted = false;
  ret[0].i = flag ? 1 : 0;
  return true;
}

// ---- javax.sound.sampled.SoundNative: PCM output to the installed AudioSink ----
namespace audio {
inline bool& lineOpen() {
  static bool open = false;
  return open;
}
inline int64_t& bytesWritten() {
  static int64_t count = 0;
  return count;
}
}  // namespace audio
inline bool soundAvailable(VM&, Slot*, Slot* ret) {
  ret[0].i = audioSink() ? 1 : 0;
  return true;
}
// static void open(float sampleRate, int bits, int channels, boolean signed, boolean bigEndian)
inline bool soundOpen(VM& vm, Slot* args, Slot*) {
  float rate = args[0].f;
  int32_t bits = args[1].i, channels = args[2].i;
  bool isSigned = args[3].i != 0, bigEndian = args[4].i != 0;
  AudioSink* sink = audioSink();
  if (!sink || audio::lineOpen() || !sink->open(rate, bits, channels, isSigned, bigEndian)) {
    return vm.throwNew("javax/sound/sampled/LineUnavailableException",
                       audio::lineOpen() ? "line is already open" : "the audio output cannot play this format");
  }
  audio::lineOpen() = true;
  return true;
}
// static int write(byte[] b, int off, int len)
inline bool soundWrite(VM& vm, Slot* args, Slot* ret) {
  Object* arr = args[0].ref;
  int32_t off = args[1].i, len = args[2].i;
  AudioSink* sink = audioSink();
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (!sink || !audio::lineOpen()) return vm.throwNew("java/lang/IllegalStateException", "line is not open");
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > arr->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", nullptr);
  }
  const uint8_t* p = reinterpret_cast<const uint8_t*>(arr->data()) + off;
  size_t done = 0;
  while (done < static_cast<size_t>(len)) {
    size_t n = sink->write(p + done, static_cast<size_t>(len) - done);
    if (n == 0) {
      vm.sleepMs(1);  // the output is full: wait for it to play
      continue;
    }
    done += n;
  }
  audio::bytesWritten() += len;
  ret[0].i = len;
  return true;
}
// static void close()
inline bool soundClose(VM&, Slot*, Slot*) {
  if (audioSink() && audio::lineOpen()) audioSink()->close();
  audio::lineOpen() = false;
  return true;
}
// static long bytesWritten()
inline bool soundBytesWritten(VM&, Slot*, Slot* ret) {
  ret[0].i = 0;
  longToSlots(audio::bytesWritten(), ret);
  return true;
}

// ---- javax.net.ssl.TlsNative: TLS connections (TJVM_WITH_TLS builds) ----------
#ifdef TJVM_WITH_TLS
inline bool tlsAvailable(VM&, Slot*, Slot* ret) {
  ret[0].i = 1;
  return true;
}
// static int open(String host, int port, int timeoutMs, boolean verify)
inline bool tlsOpen(VM& vm, Slot* args, Slot* ret) {
  std::string host = javaStringOf(vm, args[0].ref);
  std::string error, text;
  int32_t handle = tlsnet::openConnection(host, static_cast<uint16_t>(args[1].i),
                                          static_cast<uint32_t>(args[2].i), args[3].i != 0, error, text);
  if (handle == 0) {
    if (error == "connect") return vm.throwNew("java/net/ConnectException", text.c_str());
    return vm.throwNew("javax/net/ssl/SSLHandshakeException", text.c_str());
  }
  ret[0].i = handle;
  return true;
}
inline bool tlsClosedError(VM& vm) {
  return vm.throwNew("java/io/IOException", "TLS connection is closed");
}
// static int write(int handle, byte[] b, int off, int len): writes all bytes.
inline bool tlsWrite(VM& vm, Slot* args, Slot* ret) {
  tlsnet::Connection* c = tlsnet::connectionOf(args[0].i);
  Object* arr = args[1].ref;
  int32_t off = args[2].i, len = args[3].i;
  if (!c) return tlsClosedError(vm);
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > arr->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", nullptr);
  }
  const uint8_t* p = reinterpret_cast<const uint8_t*>(arr->data()) + off;
  uint32_t start = tlsnet::monotonicMillis();
  size_t done = 0;
  while (done < static_cast<size_t>(len)) {
    size_t n = c->tls.write(p + done, static_cast<size_t>(len) - done);
    if (n > 0) {
      done += n;
      continue;
    }
    if (!c->tls.connected()) return tlsClosedError(vm);
    if (tlsnet::monotonicMillis() - start > 30000) {
      return vm.throwNew("java/net/SocketTimeoutException", "write timed out");
    }
    vm.sleepMs(1);
  }
  ret[0].i = len;
  return true;
}
// static int read(int handle, byte[] b, int off, int len): blocks until data arrives;
// returns -1 at the end of the stream.
inline bool tlsRead(VM& vm, Slot* args, Slot* ret) {
  tlsnet::Connection* c = tlsnet::connectionOf(args[0].i);
  Object* arr = args[1].ref;
  int32_t off = args[2].i, len = args[3].i;
  if (!c) return tlsClosedError(vm);
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > arr->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", nullptr);
  }
  if (len == 0) {
    ret[0].i = 0;
    return true;
  }
  uint8_t* p = reinterpret_cast<uint8_t*>(arr->data()) + off;
  uint32_t start = tlsnet::monotonicMillis();
  for (;;) {
    if (c->tls.available() > 0) {
      int n = c->tls.read(p, static_cast<size_t>(len));
      if (n > 0) {
        ret[0].i = n;
        return true;
      }
    }
    if (!c->tls.connected()) {
      ret[0].i = -1;
      return true;
    }
    if (tlsnet::monotonicMillis() - start > 30000) {
      return vm.throwNew("java/net/SocketTimeoutException", "read timed out");
    }
    vm.sleepMs(1);
  }
}
// static int available(int handle)
inline bool tlsAvailableBytes(VM& vm, Slot* args, Slot* ret) {
  tlsnet::Connection* c = tlsnet::connectionOf(args[0].i);
  if (!c) return tlsClosedError(vm);
  ret[0].i = c->tls.available() > 0 ? c->tls.available() : 0;
  return true;
}
// static void close(int handle)
inline bool tlsCloseNative(VM&, Slot* args, Slot*) {
  tlsnet::Connection* c = tlsnet::connectionOf(args[0].i);
  if (c) {
    c->tls.stop();
    tlsnet::connections()[static_cast<size_t>(args[0].i - 1)].reset();
  }
  return true;
}
#else
// TLS is not compiled in: availability is reported, and the operations refuse.
inline bool tlsAvailable(VM&, Slot*, Slot* ret) {
  ret[0].i = 0;
  return true;
}
inline bool tlsUnsupported(VM& vm, Slot*, Slot*) {
  return vm.throwNew("java/lang/UnsupportedOperationException", "TLS is not available on this platform");
}
#define tlsOpen tlsUnsupported
#define tlsWrite tlsUnsupported
#define tlsRead tlsUnsupported
#define tlsAvailableBytes tlsUnsupported
#define tlsCloseNative tlsUnsupported
#endif  // TJVM_WITH_TLS

// ---- java.io.FileSystemNative: files through the installed FileSystem ----------
namespace fileio {
inline FileSystem* fs() { return fileSystem(); }
// Opens a file or throws FileNotFoundException.
inline bool openOrThrow(VM& vm, const std::string& path, int mode, int32_t& handle) {
  FileSystem* f = fs();
  if (!f) return vm.throwNew("java/io/FileNotFoundException", (path + " (no file system)").c_str());
  int h = f->open(path.c_str(), mode);
  if (h < 0) return vm.throwNew("java/io/FileNotFoundException", (path + " (No such file or directory)").c_str());
  handle = h;
  vm.openFiles_.push_back(h);  // closed with the VM when the program does not close it
  return true;
}
}  // namespace fileio
inline bool fsAvailable(VM&, Slot*, Slot* ret) {
  ret[0].i = fileio::fs() ? 1 : 0;
  return true;
}
inline bool fsExists(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  ret[0].i = f && f->exists(javaStringOf(vm, args[0].ref).c_str()) ? 1 : 0;
  return true;
}
inline bool fsIsDirectory(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  ret[0].i = f && f->isDirectory(javaStringOf(vm, args[0].ref).c_str()) ? 1 : 0;
  return true;
}
inline bool fsLength(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  longToSlots(f ? f->length(javaStringOf(vm, args[0].ref).c_str()) : -1, ret);
  return true;
}
inline bool fsLastModified(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  longToSlots(f ? f->lastModified(javaStringOf(vm, args[0].ref).c_str()) : 0, ret);
  return true;
}
inline bool fsSetLastModified(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  ret[0].i = f && f->setLastModified(javaStringOf(vm, args[0].ref).c_str(), slotsToLong(args + 1)) ? 1 : 0;
  return true;
}
// ---- java.lang.ResourceNative: the resources of the class sources (jars, directories) ------------
// Number of matches of a resource path over all sources.
inline bool resCount(VM& vm, Slot* args, Slot* ret) {
  if (!args[0].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  ret[0].i = static_cast<int32_t>(vm.resourceCount(javaStringOf(vm, args[0].ref).c_str()));
  return true;
}
// Bytes of the index-th match (null when there is none).
inline bool resRead(VM& vm, Slot* args, Slot* ret) {
  if (!args[0].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  std::string path = javaStringOf(vm, args[0].ref);
  int32_t index = args[1].i;
  ClassBytes b;
  if (index < 0 || !vm.findResource(path.c_str(), static_cast<size_t>(index), b)) {
    ret[0].ref = nullptr;
    return true;
  }
  Object* arr = vm.allocArray(vm.primArray_[T_BYTE], static_cast<uint32_t>(b.len));
  if (b.len) memcpy(arr->data(), b.data, b.len);
  if (b.owned) free(const_cast<uint8_t*>(b.data));
  ret[0].ref = arr;
  return true;
}

// ---- java.lang.invoke.MethodHandleNative: method handles and lambda factories (detail/MethodHandles.h)
// find(refc, name, desc, kind): the target of a method (kind 0 static, 1 virtual, 2 constructor), or 0.
inline bool mhFind(VM& vm, Slot* args, Slot* ret) {
  if (!args[0].ref || !args[1].ref || !args[2].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  ClassInfo* c = vm.classOfMirror(args[0].ref);
  std::string name = javaStringOf(vm, args[1].ref);
  std::string desc = javaStringOf(vm, args[2].ref);
  int32_t kind = args[3].i;
  MethodInfo* m = vm.findMethod(c, name.c_str(), desc.c_str());
  bool isStatic = m && (m->flags & ACC_STATIC) != 0;
  bool ok = m && ((kind == 0) == isStatic || kind == 2);
  MethodHandleTarget* t = nullptr;
  if (ok) {
    if (kind == 0) t = methodHandleTarget(vm, MhStatic, m, nullptr);
    else if (kind == 1) t = methodHandleTarget(vm, MhVirtual, m, nullptr);
    else t = methodHandleTarget(vm, MhConstructor, m, c);
  }
  longToSlots(static_cast<int64_t>(reinterpret_cast<intptr_t>(t)), ret);
  return true;
}
// lambda(siteDesc, samName, samDesc, target): a factory of lambda objects for the handle `target`, whose
// captured values are the parameters of siteDesc and whose interface is its return type.
inline bool mhLambda(VM& vm, Slot* args, Slot* ret) {
  if (!args[0].ref || !args[1].ref || !args[2].ref) return vm.throwNew("java/lang/NullPointerException", nullptr);
  std::string siteDesc = javaStringOf(vm, args[0].ref);
  std::string samName = javaStringOf(vm, args[1].ref);
  std::string samDesc = javaStringOf(vm, args[2].ref);
  MethodHandleTarget* t = reinterpret_cast<MethodHandleTarget*>(
      static_cast<intptr_t>(slotsToLong(args + 3)));
  if (!t || t->kind == MhLambda) return vm.throwNew("java/lang/IllegalArgumentException", "not a method handle");
  const char* ret0 = strchr(siteDesc.c_str(), ')');
  if (!ret0 || ret0[1] != 'L') return vm.throwNew("java/lang/IllegalArgumentException", siteDesc.c_str());
  std::string iface(ret0 + 2, strlen(ret0 + 2) - 1);  // "pkg/Iface" from "Lpkg/Iface;"
  uint8_t refKind = t->kind == MhStatic ? 6 : (t->kind == MhVirtual ? 5 : 8);
  ClassInfo* lc = vm.lambdaClassFor("java/lang/invoke/LambdaMetafactory", iface, samName.c_str(),
                                    samDesc.c_str(), siteDesc.c_str(), t->method, refKind,
                                    t->kind == MhConstructor ? t->cls : nullptr);
  if (!lc) return false;
  MethodHandleTarget* out = methodHandleTarget(vm, MhLambda, nullptr, lc);
  if (!out) return vm.throwNew("java/lang/OutOfMemoryError", nullptr);
  longToSlots(static_cast<int64_t>(reinterpret_cast<intptr_t>(out)), ret);
  return true;
}

// java.nio.file.PosixNative: the permission bits of a file (-1 when unknown) and how to set them.
inline bool posixMode(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  ret[0].i = f ? f->mode(javaStringOf(vm, args[0].ref).c_str()) : -1;
  return true;
}
inline bool posixSetMode(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  ret[0].i = f && f->setMode(javaStringOf(vm, args[0].ref).c_str(), args[1].i) ? 1 : 0;
  return true;
}
inline bool fsDelete(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  ret[0].i = f && f->remove(javaStringOf(vm, args[0].ref).c_str()) ? 1 : 0;
  return true;
}
inline bool fsMkdir(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  ret[0].i = f && f->mkdir(javaStringOf(vm, args[0].ref).c_str()) ? 1 : 0;
  return true;
}
inline bool fsRename(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  ret[0].i = f && f->rename(javaStringOf(vm, args[0].ref).c_str(), javaStringOf(vm, args[1].ref).c_str()) ? 1 : 0;
  return true;
}
// static String[] list(String path): null when the path is not a directory.
inline bool fsList(VM& vm, Slot* args, Slot* ret) {
  ret[0].ref = nullptr;
  FileSystem* f = fileio::fs();
  if (!f) return true;
  std::vector<std::string> names;
  if (!f->list(javaStringOf(vm, args[0].ref).c_str(), names)) return true;
  ReflectRoots roots(vm);
  Object* arr = vm.allocArray(vm.arrayClassFor("[Ljava/lang/String;"), static_cast<uint32_t>(names.size()));
  if (!arr || !roots.add(arr)) return false;
  for (size_t i = 0; i < names.size(); i++) {
    Object* s = vm.newString(names[i].c_str());
    if (!s) return false;
    reinterpret_cast<Object**>(arr->data())[i] = s;
  }
  ret[0].ref = arr;
  return true;
}
// static int open(String path, int mode)
inline bool fsOpen(VM& vm, Slot* args, Slot* ret) {
  int32_t handle = -1;
  if (!fileio::openOrThrow(vm, javaStringOf(vm, args[0].ref), args[1].i, handle)) return false;
  ret[0].i = handle;
  return true;
}
inline bool fsClosedError(VM& vm) {
  return vm.throwNew("java/io/IOException", "file is closed");
}
// static int read(int handle, byte[] b, int off, int len): -1 at the end of the file.
inline bool fsRead(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  Object* arr = args[1].ref;
  int32_t off = args[2].i, len = args[3].i;
  if (!f) return fsClosedError(vm);
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > arr->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", nullptr);
  }
  if (len == 0) {
    ret[0].i = 0;
    return true;
  }
  int n = f->read(args[0].i, reinterpret_cast<uint8_t*>(arr->data()) + off, static_cast<size_t>(len));
  if (n < 0) return vm.throwNew("java/io/IOException", "read failed");
  ret[0].i = n == 0 ? -1 : n;
  return true;
}
// static void write(int handle, byte[] b, int off, int len)
inline bool fsWrite(VM& vm, Slot* args, Slot*) {
  FileSystem* f = fileio::fs();
  Object* arr = args[1].ref;
  int32_t off = args[2].i, len = args[3].i;
  if (!f) return fsClosedError(vm);
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > arr->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", nullptr);
  }
  if (!f->write(args[0].i, reinterpret_cast<const uint8_t*>(arr->data()) + off, static_cast<size_t>(len))) {
    return vm.throwNew("java/io/IOException", "write failed");
  }
  return true;
}
// static void seek(int handle, long position)
inline bool fsSeek(VM& vm, Slot* args, Slot*) {
  FileSystem* f = fileio::fs();
  if (!f) return fsClosedError(vm);
  if (!f->seek(args[0].i, slotsToLong(args + 1))) return vm.throwNew("java/io/IOException", "seek failed");
  return true;
}
inline bool fsTell(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  if (!f) return fsClosedError(vm);
  longToSlots(f->tell(args[0].i), ret);
  return true;
}
inline bool fsSize(VM& vm, Slot* args, Slot* ret) {
  FileSystem* f = fileio::fs();
  if (!f) return fsClosedError(vm);
  longToSlots(f->size(args[0].i), ret);
  return true;
}
inline bool fsClose(VM& vm, Slot* args, Slot*) {
  FileSystem* f = fileio::fs();
  if (f && args[0].i >= 0) {
    f->close(args[0].i);
    auto it = std::find(vm.openFiles_.begin(), vm.openFiles_.end(), args[0].i);
    if (it != vm.openFiles_.end()) vm.openFiles_.erase(it);
  }
  return true;
}

// ---- arduino.Arduino, arduino.SPI, arduino.Wire: the Arduino API (see Hal.h) ----------
inline bool ardPinMode(VM&, Slot* a, Slot*) { arduinoHal().pinMode(a[0].i, a[1].i); return true; }
inline bool ardDigitalWrite(VM&, Slot* a, Slot*) { arduinoHal().digitalWrite(a[0].i, a[1].i); return true; }
inline bool ardDigitalRead(VM&, Slot* a, Slot* r) { r[0].i = arduinoHal().digitalRead(a[0].i); return true; }
inline bool ardAnalogRead(VM&, Slot* a, Slot* r) { r[0].i = arduinoHal().analogRead(a[0].i); return true; }
inline bool ardAnalogWrite(VM&, Slot* a, Slot*) { arduinoHal().analogWrite(a[0].i, a[1].i); return true; }
inline bool ardAnalogReadResolution(VM&, Slot* a, Slot*) { arduinoHal().analogReadResolution(a[0].i); return true; }
inline bool ardAnalogWriteResolution(VM&, Slot* a, Slot*) { arduinoHal().analogWriteResolution(a[0].i); return true; }
inline bool ardLedBuiltin(VM&, Slot*, Slot* r) {
#ifdef LED_BUILTIN
  r[0].i = LED_BUILTIN;
#else
  r[0].i = 13;
#endif
  return true;
}
inline bool ardDelay(VM& vm, Slot* a, Slot*) {
  int64_t ms = slotsToLong(a);
  if (ms < 0) ms = 0;
  vm.sleepCurrent(static_cast<uint32_t>(ms));  // other threads run meanwhile
  return true;
}
inline bool ardDelayMicroseconds(VM&, Slot* a, Slot*) {
  arduinoHal().delayMicroseconds(static_cast<uint32_t>(a[0].i));
  return true;
}
inline bool ardMillis(VM& vm, Slot*, Slot* r) { longToSlots(static_cast<int64_t>(vm.millis()), r); return true; }
inline bool ardMicros(VM&, Slot*, Slot* r) { longToSlots(static_cast<int64_t>(arduinoHal().micros()), r); return true; }
inline bool ardSpiBegin(VM&, Slot*, Slot*) { arduinoHal().spiBegin(); return true; }
inline bool ardSpiEnd(VM&, Slot*, Slot*) { arduinoHal().spiEnd(); return true; }
inline bool ardSpiSetFrequency(VM&, Slot* a, Slot*) { arduinoHal().spiSetFrequency(static_cast<uint32_t>(a[0].i)); return true; }
inline bool ardSpiSetDataMode(VM&, Slot* a, Slot*) { arduinoHal().spiSetDataMode(a[0].i); return true; }
inline bool ardSpiSetBitOrder(VM&, Slot* a, Slot*) { arduinoHal().spiSetBitOrder(a[0].i); return true; }
inline bool ardSpiTransfer(VM&, Slot* a, Slot* r) { r[0].i = arduinoHal().spiTransfer(a[0].i) & 0xFF; return true; }
// static void transfer(byte[] b, int off, int len): replaces the bytes with the replies.
inline bool ardSpiTransferBlock(VM& vm, Slot* a, Slot*) {
  Object* arr = a[0].ref;
  int32_t off = a[1].i, len = a[2].i;
  if (!arr) return vm.throwNew("java/lang/NullPointerException", nullptr);
  if (off < 0 || len < 0 || static_cast<uint32_t>(off) + static_cast<uint32_t>(len) > arr->length) {
    return vm.throwNew("java/lang/IndexOutOfBoundsException", nullptr);
  }
  int8_t* p = reinterpret_cast<int8_t*>(arr->data()) + off;
  for (int32_t i = 0; i < len; i++) p[i] = static_cast<int8_t>(arduinoHal().spiTransfer(p[i] & 0xFF));
  return true;
}
inline bool ardWireBegin(VM&, Slot*, Slot*) { arduinoHal().wireBegin(); return true; }
inline bool ardWireEnd(VM&, Slot*, Slot*) { arduinoHal().wireEnd(); return true; }
inline bool ardWireSetClock(VM&, Slot* a, Slot*) { arduinoHal().wireSetClock(static_cast<uint32_t>(a[0].i)); return true; }
inline bool ardWireBeginTransmission(VM&, Slot* a, Slot*) { arduinoHal().wireBeginTransmission(a[0].i); return true; }
inline bool ardWireWrite(VM&, Slot* a, Slot*) { arduinoHal().wireWrite(a[0].i); return true; }
inline bool ardWireEndTransmission(VM&, Slot*, Slot* r) { r[0].i = arduinoHal().wireEndTransmission(); return true; }
inline bool ardWireRequestFrom(VM&, Slot* a, Slot* r) { r[0].i = arduinoHal().wireRequestFrom(a[0].i, a[1].i); return true; }
inline bool ardWireAvailable(VM&, Slot*, Slot* r) { r[0].i = arduinoHal().wireAvailable(); return true; }
inline bool ardWireRead(VM&, Slot*, Slot* r) { r[0].i = arduinoHal().wireRead(); return true; }

inline void VM::installBuiltins() {
  using namespace builtins;

  // java.lang.Object must exist before any array class (its superclass).
  clsObject_ = ClassBuilder(*this, "java/lang/Object", nullptr)
                   .method("<init>", "()V", objInit)
                   .method("hashCode", "()I", objHashCode)
                   .method("equals", "(Ljava/lang/Object;)Z", objEquals)
                   .method("toString", "()Ljava/lang/String;", objToString)
                   .method("clone", "()Ljava/lang/Object;", objClone)
                   .method("getClass", "()Ljava/lang/Class;", objGetClass)
                   .method("wait", "()V", objWait)
                   .method("wait", "(J)V", objWaitTimed)
                   .method("notify", "()V", objNotify)
                   .method("notifyAll", "()V", objNotifyAll)
                   .done();

  primArray_[T_BOOLEAN] = arrayClassFor("[Z");
  primArray_[T_CHAR] = arrayClassFor("[C");
  primArray_[T_FLOAT] = arrayClassFor("[F");
  primArray_[T_DOUBLE] = arrayClassFor("[D");
  primArray_[T_BYTE] = arrayClassFor("[B");
  primArray_[T_SHORT] = arrayClassFor("[S");
  primArray_[T_INT] = arrayClassFor("[I");
  primArray_[T_LONG] = arrayClassFor("[J");
  arrayClassFor("[Ljava/lang/Object;");

  ClassBuilder(*this, "java/lang/Runnable", "java/lang/Object",
               ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT)
      .abstractMethod("run", "()V")
      .done();

  ClassBuilder(*this, "java/lang/Comparable", "java/lang/Object",
               ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT)
      .abstractMethod("compareTo", "(Ljava/lang/Object;)I")
      .done();

  ClassBuilder(*this, "java/lang/CharSequence", "java/lang/Object",
               ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT)
      .abstractMethod("length", "()I")
      .abstractMethod("charAt", "(I)C")
      .abstractMethod("toString", "()Ljava/lang/String;")
      .abstractMethod("subSequence", "(II)Ljava/lang/CharSequence;")
      .done();

  clsString_ = ClassBuilder(*this, "java/lang/String", "java/lang/Object")
                   .implements("java/lang/Comparable")
                   .implements("java/lang/CharSequence")
                   .field("value", "[C")
                   .field("CASE_INSENSITIVE_ORDER", "Ljava/util/Comparator;", true)
                   .method("<clinit>", "()V", strClinit, true)
                   .method("compareTo", "(Ljava/lang/Object;)I", strCompareToObject)
                   .method("<init>", "()V", strInitEmpty)
                   .method("<init>", "([C)V", strInitChars)
                   .method("<init>", "(Ljava/lang/String;)V", strInitCopy)
                   .method("length", "()I", strLength)
                   .method("chars", "()Ljava/util/stream/IntStream;", strChars)
                   .method("isEmpty", "()Z", strIsEmpty)
                   .method("charAt", "(I)C", strCharAt)
                   .method("equals", "(Ljava/lang/Object;)Z", strEquals)
                   .method("hashCode", "()I", strHashCode)
                   .method("toString", "()Ljava/lang/String;", strToString)
                   .method("concat", "(Ljava/lang/String;)Ljava/lang/String;", strConcat)
                   .method("<init>", "([B)V", strInitBytes)
                   .method("<init>", "([CII)V", strInitCharsRange)
                   .method("<init>", "(Ljava/lang/StringBuilder;)V", strInitBuilder)
                   .method("equalsIgnoreCase", "(Ljava/lang/String;)Z", strEqualsIgnoreCase)
                   .method("compareTo", "(Ljava/lang/String;)I", strCompareTo)
                   .method("compareToIgnoreCase", "(Ljava/lang/String;)I", strCompareToIgnoreCase)
                   .method("substring", "(I)Ljava/lang/String;", strSubstring1)
                   .method("substring", "(II)Ljava/lang/String;", strSubstring2)
                   .method("subSequence", "(II)Ljava/lang/CharSequence;", strSubstring2)
                   .method("indexOf", "(I)I", strIndexOfChar)
                   .method("indexOf", "(II)I", strIndexOfCharFrom)
                   .method("indexOf", "(Ljava/lang/String;)I", strIndexOfString)
                   .method("indexOf", "(Ljava/lang/String;I)I", strIndexOfStringFrom)
                   .method("lastIndexOf", "(I)I", strLastIndexOfChar)
                   .method("lastIndexOf", "(II)I", strLastIndexOfCharFrom)
                   .method("lastIndexOf", "(Ljava/lang/String;)I", strLastIndexOfString)
                   .method("lastIndexOf", "(Ljava/lang/String;I)I", strLastIndexOfStringFrom)
                   .method("startsWith", "(Ljava/lang/String;)Z", strStartsWith)
                   .method("startsWith", "(Ljava/lang/String;I)Z", strStartsWithOffset)
                   .method("endsWith", "(Ljava/lang/String;)Z", strEndsWith)
                   .method("contains", "(Ljava/lang/CharSequence;)Z", strContains)
                   .method("contentEquals", "(Ljava/lang/CharSequence;)Z", strContentEquals)
                   .method("replace", "(CC)Ljava/lang/String;", strReplaceChar)
                   .method("replace", "(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;", strReplaceSequence)
                   .method("trim", "()Ljava/lang/String;", strTrim)
                   .method("toUpperCase", "()Ljava/lang/String;", strToUpperCase)
                   .method("toUpperCase", "(Ljava/util/Locale;)Ljava/lang/String;", strToUpperCase)
                   .method("toLowerCase", "(Ljava/util/Locale;)Ljava/lang/String;", strToLowerCase)
                   .method("toLowerCase", "()Ljava/lang/String;", strToLowerCase)
                   .method("toCharArray", "()[C", strToCharArray)
                   .method("getChars", "(II[CI)V", strGetChars)
                   .method("regionMatches", "(ILjava/lang/String;II)Z", strRegionMatches)
                   .method("regionMatches", "(ZILjava/lang/String;II)Z", strRegionMatchesIgnoreCase)
                   .method("codePointAt", "(I)I", strCodePointAt)
                   .method("intern", "()Ljava/lang/String;", strIntern)
                   .method("split", "(Ljava/lang/String;)[Ljava/lang/String;", strSplit)
                   .method("split", "(Ljava/lang/String;I)[Ljava/lang/String;", strSplitWithLimit)
                   .method("matches", "(Ljava/lang/String;)Z", strMatches)
                   .method("replaceAll", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", strReplaceAll)
                   .method("replaceFirst", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", strReplaceFirst)
                   .method("format", "(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;", strFormat, true)
                   .method("join", "(Ljava/lang/CharSequence;[Ljava/lang/CharSequence;)Ljava/lang/String;", strJoin, true)
                   .method("getBytes", "()[B", strGetBytes)
                   .method("getBytes", "(Ljava/lang/String;)[B", strGetBytesCharset)
                   .method("getBytes", "(Ljava/nio/charset/Charset;)[B", strGetBytesCharsetObj)
                   .method("<init>", "([BLjava/nio/charset/Charset;)V", strInitBytesCharsetObj)
                   .method("<init>", "([BIILjava/nio/charset/Charset;)V", strInitBytesRangeCharsetObj)
                   .method("<init>", "([BLjava/lang/String;)V", strInitBytesCharset)
                   .method("<init>", "([BII)V", strInitBytesRange)
                   .method("<init>", "([III)V", strInitCodePoints)
                   .method("<init>", "([BIILjava/lang/String;)V", strInitBytesRangeCharset)
                   .method("valueOf", "([C)Ljava/lang/String;", strValueOfCharArray, true)
                   .method("copyValueOf", "([C)Ljava/lang/String;", strValueOfCharArray, true)
                   .method("valueOf", "([CII)Ljava/lang/String;", strValueOfCharArrayRange, true)
                   .method("valueOf", "(D)Ljava/lang/String;", strValueOfDouble, true)
                   .method("valueOf", "(F)Ljava/lang/String;", strValueOfFloat, true)
                   .method("valueOf", "(I)Ljava/lang/String;", strValueOfInt, true)
                   .method("valueOf", "(J)Ljava/lang/String;", strValueOfLong, true)
                   .method("valueOf", "(Z)Ljava/lang/String;", strValueOfBool, true)
                   .method("valueOf", "(C)Ljava/lang/String;", strValueOfChar, true)
                   .method("valueOf", "(Ljava/lang/Object;)Ljava/lang/String;", strValueOfObject, true)
                   .done();

  clsStringBuilder_ = ClassBuilder(*this, "java/lang/StringBuilder", "java/lang/Object")
                          .implements("java/lang/CharSequence")
                          .field("value", "[C")
                          .field("count", "I")
                          .method("<init>", "()V", sbInit)
                          .method("append", "(Ljava/lang/String;)Ljava/lang/StringBuilder;", sbAppendString)
                          .method("append", "(I)Ljava/lang/StringBuilder;", sbAppendInt)
                          .method("append", "(J)Ljava/lang/StringBuilder;", sbAppendLong)
                          .method("append", "(C)Ljava/lang/StringBuilder;", sbAppendChar)
                          .method("appendCodePoint", "(I)Ljava/lang/StringBuilder;", sbAppendCodePoint)
                          .method("append", "(Ljava/lang/CharSequence;)Ljava/lang/StringBuilder;", sbAppendObject)
                          .method("append", "(Ljava/lang/CharSequence;)Ljava/lang/Appendable;", sbAppendObject)
                          .method("append", "(Ljava/lang/CharSequence;II)Ljava/lang/StringBuilder;", sbAppendSeqRange)
                          .method("append", "(Ljava/lang/CharSequence;II)Ljava/lang/Appendable;", sbAppendSeqRange)
                          .method("append", "(C)Ljava/lang/Appendable;", sbAppendChar)
                          .method("append", "(Z)Ljava/lang/StringBuilder;", sbAppendBool)
                          .method("append", "(Ljava/lang/Object;)Ljava/lang/StringBuilder;", sbAppendObject)
                          .method("append", "(F)Ljava/lang/StringBuilder;", sbAppendFloat)
                          .method("append", "(D)Ljava/lang/StringBuilder;", sbAppendDouble)
                          .method("length", "()I", sbLength)
                          .method("<init>", "(I)V", sbInitCapacity)
                          .method("<init>", "(Ljava/lang/String;)V", sbInitString)
                          .method("append", "([C)Ljava/lang/StringBuilder;", sbAppendCharArray)
                          .method("append", "([CII)Ljava/lang/StringBuilder;", sbAppendCharRange)
                          .method("charAt", "(I)C", sbCharAt)
                          .method("reverse", "()Ljava/lang/StringBuilder;", sbReverse)
                          .method("deleteCharAt", "(I)Ljava/lang/StringBuilder;", sbDeleteCharAt)
                          .method("delete", "(II)Ljava/lang/StringBuilder;", sbDelete)
                          .method("setCharAt", "(IC)V", sbSetCharAt)
                          .method("setLength", "(I)V", sbSetLength)
                          .method("indexOf", "(Ljava/lang/String;)I", sbIndexOf)
                          .method("indexOf", "(Ljava/lang/String;I)I", sbIndexOfFrom)
                          .method("lastIndexOf", "(Ljava/lang/String;)I", sbLastIndexOf)
                          .method("substring", "(I)Ljava/lang/String;", sbSubstring1)
                          .method("substring", "(II)Ljava/lang/String;", sbSubstring2)
                         .method("getChars", "(II[CI)V", sbGetChars)
                          .method("subSequence", "(II)Ljava/lang/CharSequence;", sbSubstring2)
                          .method("capacity", "()I", sbCapacity)
                          .method("ensureCapacity", "(I)V", sbEnsureCapacity)
                          .method("trimToSize", "()V", sbTrimToSize)
                          .method("insert", "(II)Ljava/lang/StringBuilder;", sbInsertInt)
                          .method("insert", "(IZ)Ljava/lang/StringBuilder;", sbInsertBool)
                          .method("insert", "(ILjava/lang/Object;)Ljava/lang/StringBuilder;", sbInsertObject)
                          .method("insert", "(I[CII)Ljava/lang/StringBuilder;", sbInsertCharArray)
                          .method("insert", "(IC)Ljava/lang/StringBuilder;", sbInsertChar)
                          .method("insert", "(ILjava/lang/String;)Ljava/lang/StringBuilder;", sbInsertString)
                          .method("toString", "()Ljava/lang/String;", sbToString)
                          .done();

  // Throwable and the exception classes. Every class below gets the same two
  // constructors; the message lives in field 0 inherited from Throwable.
  clsThrowable_ = ClassBuilder(*this, "java/lang/Throwable", "java/lang/Object")
                      .field("message", "Ljava/lang/String;")
                      .field("cause", "Ljava/lang/Throwable;")
                      .field("trace", "[Ljava/lang/Object;")
                      .field("suppressed", "[Ljava/lang/Throwable;")
                      .method("<init>", "()V", throwableInit0)
                      .method("<init>", "(Ljava/lang/String;)V", throwableInit1)
                      .method("<init>", "(Ljava/lang/String;Ljava/lang/Throwable;)V", throwableInit2)
                      .method("<init>", "(Ljava/lang/Throwable;)V", throwableInit3)
                      .method("getCause", "()Ljava/lang/Throwable;", throwableGetCause)
                      .method("getMessage", "()Ljava/lang/String;", throwableGetMessage)
                      .method("toString", "()Ljava/lang/String;", throwableToString)
                      .method("getStackTrace", "()[Ljava/lang/StackTraceElement;", throwableGetStackTrace)
                      .method("getLocalizedMessage", "()Ljava/lang/String;", throwableGetLocalizedMessage)
                      .method("addSuppressed", "(Ljava/lang/Throwable;)V", throwableAddSuppressed)
                      .method("getSuppressed", "()[Ljava/lang/Throwable;", throwableGetSuppressed)
                      .method("initCause", "(Ljava/lang/Throwable;)Ljava/lang/Throwable;", throwableInitCause)
                      .method("printStackTrace", "()V", throwablePrintStackTrace)
                      .method("printStackTrace", "(Ljava/io/PrintStream;)V", throwablePrintStackTrace)
                      .done();

  struct ExcDef {
    const char* name;
    const char* super;
  };
  static const ExcDef exceptions[] = {
      {"java/lang/Exception", "java/lang/Throwable"},
      {"java/lang/Error", "java/lang/Throwable"},
      {"java/lang/RuntimeException", "java/lang/Exception"},
      {"java/lang/ArithmeticException", "java/lang/RuntimeException"},
      {"java/lang/NullPointerException", "java/lang/RuntimeException"},
      {"java/lang/ClassCastException", "java/lang/RuntimeException"},
      {"java/lang/NegativeArraySizeException", "java/lang/RuntimeException"},
      {"java/lang/ArrayStoreException", "java/lang/RuntimeException"},
      {"java/lang/IllegalArgumentException", "java/lang/RuntimeException"},
      {"java/lang/IllegalStateException", "java/lang/RuntimeException"},
      {"java/lang/UnsupportedOperationException", "java/lang/RuntimeException"},
      {"java/lang/IndexOutOfBoundsException", "java/lang/RuntimeException"},
      {"java/lang/ArrayIndexOutOfBoundsException", "java/lang/IndexOutOfBoundsException"},
      {"java/lang/StringIndexOutOfBoundsException", "java/lang/IndexOutOfBoundsException"},
      {"java/lang/VirtualMachineError", "java/lang/Error"},
      {"java/lang/OutOfMemoryError", "java/lang/VirtualMachineError"},
      {"java/lang/StackOverflowError", "java/lang/VirtualMachineError"},
      {"java/lang/InternalError", "java/lang/VirtualMachineError"},
      {"java/lang/LinkageError", "java/lang/Error"},
      {"java/lang/UnsatisfiedLinkError", "java/lang/LinkageError"},
      {"java/lang/NoClassDefFoundError", "java/lang/LinkageError"},
      {"java/lang/NoSuchMethodError", "java/lang/LinkageError"},
      {"java/lang/NoSuchFieldError", "java/lang/LinkageError"},
      {"java/lang/AbstractMethodError", "java/lang/LinkageError"},
      {"java/lang/ThreadDeath", "java/lang/Error"},
      {"java/lang/ExceptionInInitializerError", "java/lang/LinkageError"},
      {"java/lang/ClassFormatError", "java/lang/LinkageError"},
      {"java/lang/ClassCircularityError", "java/lang/LinkageError"},
      {"java/lang/IncompatibleClassChangeError", "java/lang/LinkageError"},
      {"java/lang/VerifyError", "java/lang/LinkageError"},
      {"java/lang/IllegalAccessError", "java/lang/LinkageError"},
      {"java/lang/BootstrapMethodError", "java/lang/LinkageError"},
  };
  for (const ExcDef& e : exceptions) {
    ClassBuilder(*this, e.name, e.super)
        .method("<init>", "()V", throwableInit0)
        .method("<init>", "(Ljava/lang/String;)V", throwableInit1)
        .method("<init>", "(Ljava/lang/String;Ljava/lang/Throwable;)V", throwableInit2)
        .method("<init>", "(Ljava/lang/Throwable;)V", throwableInit3)
        .done();
  }

  ClassBuilder(*this, "java/lang/System", "java/lang/Object")
      .field("out", "Ljava/io/PrintStream;", true)
      .field("err", "Ljava/io/PrintStream;", true)
      .method("currentTimeMillis", "()J", sysCurrentTimeMillis, true)
      .method("nanoTime", "()J", sysNanoTime, true)
      .method("getProperty", "(Ljava/lang/String;)Ljava/lang/String;", sysGetProperty1, true)
      .method("setProperty", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", sysSetProperty, true)
      .method("clearProperty", "(Ljava/lang/String;)Ljava/lang/String;", sysClearProperty, true)
      .method("getProperties", "()Ljava/util/Properties;", sysGetProperties, true)
      .method("getSecurityManager", "()Ljava/lang/SecurityManager;", sysGetSecurityManager, true)
      .method("getenv", "()Ljava/util/Map;", sysGetenv, true)
      .method("getenv", "(Ljava/lang/String;)Ljava/lang/String;", sysGetenv1, true)
      .method("getProperty", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", sysGetProperty2, true)
      .method("console", "()Ljava/io/Console;", sysConsole, true)
      .method("lineSeparator", "()Ljava/lang/String;", sysLineSeparator, true)
      .method("arraycopy", "(Ljava/lang/Object;ILjava/lang/Object;II)V", sysArrayCopy, true)
      .method("identityHashCode", "(Ljava/lang/Object;)I", sysIdentityHashCode, true)
      .done();

  ClassBuilder(*this, "java/lang/Math", "java/lang/Object")
      .method("abs", "(I)I", mathAbsInt, true)
      .method("max", "(II)I", mathMaxInt, true)
      .method("min", "(II)I", mathMinInt, true)
      .method("sqrt", "(D)D", mathSqrt, true)
      .method("pow", "(DD)D", mathPow, true)
      .method("floor", "(D)D", mathFloor, true)
      .method("ceil", "(D)D", mathCeil, true)
      .method("round", "(D)J", mathRoundDouble, true)
      .method("round", "(F)I", mathRoundFloat, true)
      .method("abs", "(J)J", mathAbsLong, true)
      .method("abs", "(D)D", mathAbsDouble, true)
      .method("nextUp", "(D)D", mathNextUpDouble, true)
      .method("nextUp", "(F)F", mathNextUpFloat, true)
      .method("nextDown", "(D)D", mathNextDownDouble, true)
      .method("nextDown", "(F)F", mathNextDownFloat, true)
      .method("nextAfter", "(DD)D", mathNextAfterDouble, true)
      .method("nextAfter", "(FD)F", mathNextAfterFloat, true)
      .method("max", "(JJ)J", mathMaxLong, true)
      .method("min", "(JJ)J", mathMinLong, true)
      .method("toRadians", "(D)D", mathToRadians, true)
      .method("toDegrees", "(D)D", mathToDegrees, true)
      .method("sin", "(D)D", mathSin, true)
      .method("cos", "(D)D", mathCos, true)
      .method("max", "(FF)F", mathMaxFloat, true)
      .method("min", "(FF)F", mathMinFloat, true)
      .method("max", "(DD)D", mathMaxDouble, true)
      .method("min", "(DD)D", mathMinDouble, true)
      .method("log", "(D)D", mathLog, true)
      .method("log10", "(D)D", mathLog10, true)
      .done();

  bindNative("java/lang/Primitives", "of", "(Ljava/lang/String;)Ljava/lang/Class;", primitiveOf);
  bindNative("java/lang/Double", "toString", "(D)Ljava/lang/String;", dblToString);
  bindNative("java/lang/Double", "doubleToLongBits", "(D)J", dblDoubleToLongBits);
  bindNative("java/lang/Double", "hashCode", "(D)I", dblHashCode);
  bindNative("java/lang/Double", "doubleToRawLongBits", "(D)J", dblDoubleToRawLongBits);
  bindNative("java/lang/Double", "longBitsToDouble", "(J)D", dblLongBitsToDouble);
  bindNative("java/lang/Double", "parseDouble", "(Ljava/lang/String;)D", dblParse);
  bindNative("java/lang/Float", "floatToIntBits", "(F)I", fltFloatToIntBits);
  bindNative("java/lang/Float", "floatToRawIntBits", "(F)I", fltFloatToRawIntBits);
  bindNative("java/lang/Float", "intBitsToFloat", "(I)F", fltIntBitsToFloat);
#ifdef TJVM_WITH_TZDB
  bindNative("java/time/zone/TzdbData", "size", "()I", tzdbSize);
  bindNative("java/time/zone/TzdbData", "read", "(I[BII)I", tzdbRead);
#endif
#if defined(TJVM_HAS_SOCKETS) || defined(TJVM_NET_ARDUINO)
  bindNative("java/security/SecureRandom", "entropy", "([B)Z", secEntropy);
  bindNative("java/net/NetworkSystem", "resolve", "(Ljava/lang/String;)Ljava/lang/String;", netResolve);
  bindNative("java/net/NetworkSystem", "connect", "(Ljava/lang/String;I)I", netConnect);
  bindNative("java/net/NetworkSystem", "listen", "(Ljava/lang/String;II)I", netListen);
  bindNative("java/net/NetworkSystem", "setOption", "(III)V", netSetOption);
  bindNative("java/net/NetworkSystem", "localAddress", "(I)Ljava/lang/String;", netLocalAddress);
  bindNative("java/net/NetworkSystem", "localPort", "(I)I", netLocalPort);
  bindNative("java/net/NetworkSystem", "accept", "(I)I", netAccept);
  bindNative("java/net/NetworkSystem", "read", "(I[BII)I", netRead);
  bindNative("java/net/NetworkSystem", "write", "(I[BII)V", netWrite);
  bindNative("java/net/NetworkSystem", "close", "(I)V", netClose);
  bindNative("java/net/NetworkSystem", "ready", "(I)Z", netReady);
  bindNative("java/net/NetworkSystem", "peerAddress", "(I)Ljava/lang/String;", netPeerAddress);
#endif

  ClassBuilder(*this, "java/lang/reflect/Array", "java/lang/Object")
      .method("newInstance", "(Ljava/lang/Class;I)Ljava/lang/Object;", arrNewInstance, true)
      .method("getLength", "(Ljava/lang/Object;)I", arrGetLength, true)
      .method("get", "(Ljava/lang/Object;I)Ljava/lang/Object;", arrGet, true)
      .method("set", "(Ljava/lang/Object;ILjava/lang/Object;)V", arrSet, true)
      .done();

  // Reflection interfaces implemented by Class. Built-in, like CharSequence, so that
  // Class can be linked without loading library classes.
  // The methods are declared here so that calls through the interface resolve; the implementing classes
  // (Class, and the members in lib/java/lang/reflect) provide them.
  ClassBuilder(*this, "java/lang/reflect/AnnotatedElement", "java/lang/Object",
               ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT)
      .method("getAnnotation", "(Ljava/lang/Class;)Ljava/lang/annotation/Annotation;", abstractElementCall)
      .method("getAnnotations", "()[Ljava/lang/annotation/Annotation;", abstractElementCall)
      .method("getDeclaredAnnotations", "()[Ljava/lang/annotation/Annotation;", abstractElementCall)
      .method("isAnnotationPresent", "(Ljava/lang/Class;)Z", abstractElementCall)
      .done();
  ClassBuilder(*this, "java/lang/reflect/GenericDeclaration", "java/lang/Object",
               ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT)
      .implements("java/lang/reflect/AnnotatedElement")
      .method("getTypeParameters", "()[Ljava/lang/reflect/TypeVariable;", abstractElementCall)
      .done();
  // Type.getTypeName() of an object that is not a class (the default: its toString()).
  ClassBuilder(*this, "java/lang/reflect/Type", "java/lang/Object", ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT)
      .method("getTypeName", "()Ljava/lang/String;", typeGetTypeName)
      .done();
  clsClass_ = ClassBuilder(*this, "java/lang/Class", "java/lang/Object")
                  .implements("java/lang/reflect/Type")
                  .implements("java/lang/reflect/GenericDeclaration")
                  .implements("java/lang/reflect/AnnotatedElement")
                  .field("handle", "J")
                  .method("getName", "()Ljava/lang/String;", classGetName)
                  .method("toString", "()Ljava/lang/String;", classToString)
                  .method("desiredAssertionStatus", "()Z", classAssertionsOff)
                  .method("getComponentType", "()Ljava/lang/Class;", classGetComponentType)
                  .method("getClassLoader", "()Ljava/lang/ClassLoader;", classGetClassLoader)
                  .method("isInstance", "(Ljava/lang/Object;)Z", classIsInstance)
                  .method("cast", "(Ljava/lang/Object;)Ljava/lang/Object;", classCast)
                  .method("isAssignableFrom", "(Ljava/lang/Class;)Z", classIsAssignableFrom)
                  .method("asSubclass", "(Ljava/lang/Class;)Ljava/lang/Class;", classAsSubclass)
                  .method("getPackage", "()Ljava/lang/Package;", classGetPackage)
                  .method("isAnnotation", "()Z", classIsAnnotation)
                  .method("getModule", "()Ljava/lang/Module;", classGetModule)
                  .method("getEnclosingMethod", "()Ljava/lang/reflect/Method;", classNoEnclosingMethod)
                  .method("getTypeParameters", "()[Ljava/lang/reflect/TypeVariable;", classTypeParameters)
                  .method("getGenericInterfaces", "()[Ljava/lang/reflect/Type;", classGetGenericInterfaces)
                  .method("getTypeName", "()Ljava/lang/String;", classGetName)
                  .method("isInterface", "()Z", classIsInterface)
                  .method("isArray", "()Z", classIsArray)
                  .method("isPrimitive", "()Z", classIsPrimitive)
                  .method("getSuperclass", "()Ljava/lang/Class;", classGetSuperclass)
                  .method("getSimpleName", "()Ljava/lang/String;", classGetSimpleName)
                  .method("forName", "(Ljava/lang/String;)Ljava/lang/Class;", classForName, true)
                  .method("forName", "(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;", classForName3, true)
                  .method("newInstance", "()Ljava/lang/Object;", classNewInstance)
                  .method("getModifiers", "()I", classGetModifiers)
                  .method("getAnnotation", "(Ljava/lang/Class;)Ljava/lang/annotation/Annotation;", classAnnotation)
                  .method("isAnnotationPresent", "(Ljava/lang/Class;)Z", classIsAnnotationPresent)
                  .method("getAnnotations", "()[Ljava/lang/annotation/Annotation;", classAnnotations)
                  .method("getDeclaredAnnotations", "()[Ljava/lang/annotation/Annotation;", classAnnotations)
                  .method("isAnonymousClass", "()Z", classIsAnonymous)
                  .method("isMemberClass", "()Z", classIsMember)
                  .method("isLocalClass", "()Z", classNoEnclosingFalse)
                  .method("isEnum", "()Z", classIsEnum)
                  .method("isSynthetic", "()Z", classIsSynthetic)
                  .method("getEnumConstants", "()[Ljava/lang/Object;", classGetEnumConstants)
                  .method("getInterfaces", "()[Ljava/lang/Class;", classGetInterfaces)
                  .method("getGenericSuperclass", "()Ljava/lang/reflect/Type;", classGetGenericSuperclass)
                  .method("getEnclosingClass", "()Ljava/lang/Class;", classNoEnclosing)
                  .method("getDeclaringClass", "()Ljava/lang/Class;", classNoEnclosing)
                  .method("getDeclaredFields", "()[Ljava/lang/reflect/Field;", classGetDeclaredFields)
                  .method("getResource", "(Ljava/lang/String;)Ljava/net/URL;", classGetResource)
                  .method("getResourceAsStream", "(Ljava/lang/String;)Ljava/io/InputStream;", classGetResourceAsStream)
                  .method("getClassLoader", "()Ljava/lang/ClassLoader;", sysNullResult)
                  .method("getFields", "()[Ljava/lang/reflect/Field;", classGetFields)
                  .method("getDeclaredField", "(Ljava/lang/String;)Ljava/lang/reflect/Field;", classGetDeclaredField)
                  .method("getField", "(Ljava/lang/String;)Ljava/lang/reflect/Field;", classGetField)
                  .method("getDeclaredMethods", "()[Ljava/lang/reflect/Method;", classGetDeclaredMethods)
                  .method("getMethods", "()[Ljava/lang/reflect/Method;", classGetMethods)
                  .method("getDeclaredMethod", "(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;", classGetDeclaredMethod)
                  .method("getMethod", "(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;", classGetMethod)
                  .method("getDeclaredConstructors", "()[Ljava/lang/reflect/Constructor;", classGetDeclaredConstructors)
                  .method("getConstructors", "()[Ljava/lang/reflect/Constructor;", classGetConstructors)
                  .method("getDeclaredConstructor", "([Ljava/lang/Class;)Ljava/lang/reflect/Constructor;", classGetDeclaredConstructor)
                  .method("getConstructor", "([Ljava/lang/Class;)Ljava/lang/reflect/Constructor;", classGetConstructor)
                  .done();
  // Natives of the Arduino API (arduino.Arduino, arduino.SPI, arduino.Wire).
  const char* A = "arduino/Arduino";
  bindNative(A, "pinMode", "(II)V", ardPinMode);
  bindNative(A, "digitalWrite", "(II)V", ardDigitalWrite);
  bindNative(A, "digitalRead", "(I)I", ardDigitalRead);
  bindNative(A, "analogRead", "(I)I", ardAnalogRead);
  bindNative(A, "analogWrite", "(II)V", ardAnalogWrite);
  bindNative(A, "analogReadResolution", "(I)V", ardAnalogReadResolution);
  bindNative(A, "analogWriteResolution", "(I)V", ardAnalogWriteResolution);
  bindNative(A, "ledBuiltin", "()I", ardLedBuiltin);
  bindNative(A, "delay", "(J)V", ardDelay);
  bindNative(A, "delayMicroseconds", "(I)V", ardDelayMicroseconds);
  bindNative(A, "millis", "()J", ardMillis);
  bindNative(A, "micros", "()J", ardMicros);
  const char* S = "arduino/SPI";
  bindNative(S, "begin", "()V", ardSpiBegin);
  bindNative(S, "end", "()V", ardSpiEnd);
  bindNative(S, "setFrequency", "(I)V", ardSpiSetFrequency);
  bindNative(S, "setDataMode", "(I)V", ardSpiSetDataMode);
  bindNative(S, "setBitOrder", "(I)V", ardSpiSetBitOrder);
  bindNative(S, "transfer", "(I)I", ardSpiTransfer);
  bindNative(S, "transfer", "([BII)V", ardSpiTransferBlock);
  const char* W = "arduino/Wire";
  bindNative(W, "begin", "()V", ardWireBegin);
  bindNative(W, "end", "()V", ardWireEnd);
  bindNative(W, "setClock", "(I)V", ardWireSetClock);
  bindNative(W, "beginTransmission", "(I)V", ardWireBeginTransmission);
  bindNative(W, "write", "(I)V", ardWireWrite);
  bindNative(W, "endTransmission", "()I", ardWireEndTransmission);
  bindNative(W, "requestFrom", "(II)I", ardWireRequestFrom);
  bindNative(W, "available", "()I", ardWireAvailable);
  bindNative(W, "read", "()I", ardWireRead);
  // Natives of java.lang.Thread (green threads).
  bindNative("java/lang/Thread", "start0", "()V", threadStart0);
  bindNative("java/lang/Thread", "current0", "()Ljava/lang/Thread;", threadCurrent0);
  bindNative("java/lang/Thread", "bindMain0", "(Ljava/lang/Thread;)V", threadBindMain0);
  bindNative("java/lang/Thread", "sleep", "(J)V", threadSleep);
  bindNative("java/lang/Thread", "yield", "()V", threadYield);
  bindNative("java/lang/Thread", "join0", "(J)V", threadJoin0);
  bindNative("java/lang/Thread", "isAlive0", "()Z", threadIsAlive0);
  bindNative("java/lang/Thread", "interrupt0", "()V", threadInterrupt0);
  bindNative("java/lang/Thread", "isInterrupted0", "(Z)Z", threadIsInterrupted0);
  // Natives of javax.sound.sampled.SoundNative.
  bindNative("javax/sound/sampled/SoundNative", "available", "()Z", soundAvailable);
  bindNative("javax/sound/sampled/SoundNative", "open", "(FIIZZ)V", soundOpen);
  bindNative("javax/sound/sampled/SoundNative", "write", "([BII)I", soundWrite);
  bindNative("javax/sound/sampled/SoundNative", "close", "()V", soundClose);
  bindNative("javax/sound/sampled/SoundNative", "bytesWritten", "()J", soundBytesWritten);
  // Natives of java.io.FileSystemNative.
  bindNative("java/io/FileSystemNative", "available", "()Z", fsAvailable);
  bindNative("java/io/FileSystemNative", "exists", "(Ljava/lang/String;)Z", fsExists);
  bindNative("java/io/FileSystemNative", "isDirectory", "(Ljava/lang/String;)Z", fsIsDirectory);
  bindNative("java/io/FileSystemNative", "length", "(Ljava/lang/String;)J", fsLength);
  bindNative("java/io/FileSystemNative", "lastModified", "(Ljava/lang/String;)J", fsLastModified);
  bindNative("java/io/FileSystemNative", "setLastModified", "(Ljava/lang/String;J)Z", fsSetLastModified);
  bindNative("java/lang/PropertyNative", "userNames", "()[Ljava/lang/String;", sysUserPropertyNames);
  bindNative("java/lang/reflect/AccessibleObject", "annotation0", "(Ljava/lang/Class;)Ljava/lang/annotation/Annotation;", memberAnnotation);
  bindNative("java/lang/reflect/AccessibleObject", "annotations0", "()[Ljava/lang/annotation/Annotation;", memberAnnotations);
  bindNative("java/lang/reflect/Executable", "parameterAnnotations0", "()[[Ljava/lang/annotation/Annotation;", memberParameterAnnotations);
  bindNative("java/lang/reflect/GenericTypes", "classSignature", "(Ljava/lang/Class;)Ljava/lang/String;", genericClassSignature);
  bindNative("java/lang/Thread", "frames0", "()[Ljava/lang/Object;", threadFrames);
  bindNative("java/lang/reflect/GenericTypes", "memberSignature", "(Ljava/lang/reflect/AccessibleObject;)Ljava/lang/String;", memberSignature);
  bindNative("java/lang/ResourceNative", "count", "(Ljava/lang/String;)I", resCount);
  bindNative("java/lang/invoke/MethodHandleNative", "find", "(Ljava/lang/Class;Ljava/lang/String;Ljava/lang/String;I)J", mhFind);
  bindNative("java/lang/invoke/MethodHandleNative", "lambda", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)J", mhLambda);
  bindNative("java/lang/ResourceNative", "read", "(Ljava/lang/String;I)[B", resRead);
  bindNative("java/nio/file/PosixNative", "mode", "(Ljava/lang/String;)I", posixMode);
  bindNative("java/nio/file/PosixNative", "setMode", "(Ljava/lang/String;I)Z", posixSetMode);
  bindNative("java/io/FileSystemNative", "delete", "(Ljava/lang/String;)Z", fsDelete);
  bindNative("java/io/FileSystemNative", "mkdir", "(Ljava/lang/String;)Z", fsMkdir);
  bindNative("java/io/FileSystemNative", "rename", "(Ljava/lang/String;Ljava/lang/String;)Z", fsRename);
  bindNative("java/io/FileSystemNative", "list", "(Ljava/lang/String;)[Ljava/lang/String;", fsList);
  bindNative("java/io/FileSystemNative", "open", "(Ljava/lang/String;I)I", fsOpen);
  bindNative("java/io/FileSystemNative", "read", "(I[BII)I", fsRead);
  bindNative("java/io/FileSystemNative", "write", "(I[BII)V", fsWrite);
  bindNative("java/io/FileSystemNative", "seek", "(IJ)V", fsSeek);
  bindNative("java/io/FileSystemNative", "tell", "(I)J", fsTell);
  bindNative("java/io/FileSystemNative", "size", "(I)J", fsSize);
  bindNative("java/io/FileSystemNative", "close", "(I)V", fsClose);
  // Natives of javax.net.ssl.TlsNative.
  bindNative("javax/net/ssl/TlsNative", "available", "()Z", tlsAvailable);
  bindNative("javax/net/ssl/TlsNative", "open", "(Ljava/lang/String;IIZ)I", tlsOpen);
  bindNative("javax/net/ssl/TlsNative", "write", "(I[BII)I", tlsWrite);
  bindNative("javax/net/ssl/TlsNative", "read", "(I[BII)I", tlsRead);
  bindNative("javax/net/ssl/TlsNative", "available", "(I)I", tlsAvailableBytes);
  bindNative("javax/net/ssl/TlsNative", "close", "(I)V", tlsCloseNative);
  // Natives of the reflection classes (declared native in lib/java/lang/reflect).
  bindNative("java/lang/reflect/AccessibleObject", "typeOf", "(Ljava/lang/String;)Ljava/lang/Class;", reflectTypeOf);
  bindNative("java/lang/reflect/Field", "get0", "(Ljava/lang/Object;)Ljava/lang/Object;", reflectFieldGet);
  bindNative("java/lang/reflect/Field", "set0", "(Ljava/lang/Object;Ljava/lang/Object;)V", reflectFieldSet);
  bindNative("java/lang/reflect/Method", "invoke0",
             "(Ljava/lang/Object;[Ljava/lang/Object;[Ljava/lang/Throwable;)Ljava/lang/Object;", reflectInvoke);
  bindNative("java/lang/reflect/Constructor", "newInstance0",
             "([Ljava/lang/Object;[Ljava/lang/Throwable;)Ljava/lang/Object;", reflectNewInstance);

  ClassBuilder(*this, "java/lang/Enum", "java/lang/Object")
      .implements("java/lang/Comparable")
      .field("name", "Ljava/lang/String;")
      .field("ordinal", "I")
      .method("<init>", "(Ljava/lang/String;I)V", enumInit)
      .method("name", "()Ljava/lang/String;", enumName)
      .method("ordinal", "()I", enumOrdinal)
      .method("compareTo", "(Ljava/lang/Enum;)I", enumCompareTo)
      .method("compareTo", "(Ljava/lang/Object;)I", enumCompareToObject)
      .method("getDeclaringClass", "()Ljava/lang/Class;", enumGetDeclaringClass)
      .method("toString", "()Ljava/lang/String;", enumName)
      .method("valueOf", "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;", enumValueOf, true)
      .done();

  ClassBuilder(*this, "java/lang/Runtime", "java/lang/Object")
      .method("getRuntime", "()Ljava/lang/Runtime;", rtGetRuntime, true)
      .method("freeMemory", "()J", rtFreeMemory)
      .method("totalMemory", "()J", rtTotalMemory)
      .method("maxMemory", "()J", rtMaxMemory)
      .method("availableProcessors", "()I", rtProcessors)
      .method("gc", "()V", rtGc)
      .method("addShutdownHook", "(Ljava/lang/Thread;)V", rtAddShutdownHook)
      .method("removeShutdownHook", "(Ljava/lang/Thread;)Z", rtRemoveShutdownHook)
      .done();

  clsPrintStream_ = ClassBuilder(*this, "java/io/PrintStream", "java/lang/Object")
                        .field("fd", "I")
                        .field("target", "Ljava/io/OutputStream;")
                        .method("flush", "()V", printFlush)
                        .method("<init>", "(Ljava/io/OutputStream;)V", printInitStream)
                        .method("<init>", "(Ljava/io/OutputStream;Z)V", printInitStream)
                        .method("write", "(I)V", printWriteByte)
                        .method("write", "([B)V", printWriteAll)
                        .method("write", "([BII)V", printWriteRange)
                        .method("print", "(Z)V", printImpl<1, false>)
                        .method("print", "(C)V", printImpl<2, false>)
                        .method("print", "(I)V", printImpl<3, false>)
                        .method("print", "(J)V", printImpl<4, false>)
                        .method("print", "(F)V", printImpl<5, false>)
                        .method("print", "(D)V", printImpl<6, false>)
                        .method("print", "(Ljava/lang/String;)V", printImpl<7, false>)
                        .method("print", "(Ljava/lang/Object;)V", printImpl<8, false>)
                        .method("println", "()V", printImpl<0, true>)
                        .method("println", "(Z)V", printImpl<1, true>)
                        .method("println", "(C)V", printImpl<2, true>)
                        .method("println", "(I)V", printImpl<3, true>)
                        .method("println", "(J)V", printImpl<4, true>)
                        .method("println", "(F)V", printImpl<5, true>)
                        .method("println", "(D)V", printImpl<6, true>)
                        .method("println", "(Ljava/lang/String;)V", printImpl<7, true>)
                        .method("println", "(Ljava/lang/Object;)V", printImpl<8, true>)
                        .done();

  // System.out / System.err: PrintStream instances stored in static fields.
  ClassInfo* sys = findClass("java/lang/System");
  Object* out = newInstance(clsPrintStream_);
  Object* err = out ? newInstance(clsPrintStream_) : nullptr;
  if (sys && out && err) {
    out->fields()[0].i = 1;
    err->fields()[0].i = 2;
    for (FieldInfo* f : sys->fields) {
      if (strcmp(f->name, "out") == 0) sys->statics[f->slot].ref = out;
      if (strcmp(f->name, "err") == 0) sys->statics[f->slot].ref = err;
    }
  }

  // Pre-allocated so an out-of-memory condition can always be raised.
  ClassInfo* oomCls = findClass("java/lang/OutOfMemoryError");
  oomError_ = oomCls ? newInstance(oomCls) : nullptr;
  if (oomError_) {
    // Stays alive for the VM lifetime; roots are scanned in markRoots().
  }
}

// Virtual toString() call from native code. `out` is null for a null
// reference. Returns false (with an exception pending) on failure.
inline bool VM::callToString(Object* o, Object*& out) {
  out = nullptr;
  if (!o) return true;
  if (o->cls == clsString_) {
    out = o;
    return true;
  }
  MethodInfo* m = findVirtual(o->cls, "toString", "()Ljava/lang/String;");
  if (!m) return throwNew("java/lang/NoSuchMethodError", "toString()");
  Slot* base = stackTop_;
  if (base + m->maxLocals + m->maxStack > stackEnd_) {
    return throwNew("java/lang/StackOverflowError", nullptr);
  }
  base[0].ref = o;  // the receiver becomes the callee's local 0 (a GC root)
  if (!invokeMethod(m, base)) return false;
  out = base[0].ref;
  return true;
}

}  // namespace TinyJVM
