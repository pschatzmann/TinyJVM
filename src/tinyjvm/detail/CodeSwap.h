// Code swapping: the bytecode of rarely used classes is written to files (through the
// installed FileSystem) and read back on the next call. The MethodInfo and ClassInfo
// records stay in RAM, so every reference to them remains valid; only the code and the
// exception tables are moved.
//
// Swap file layout (little endian): for each method with code, in declaration order,
//   u32 codeLength, code bytes, u32 excCount, excCount x (u16 startPc, endPc, handlerPc, catchType)
#pragma once

namespace TinyJVM {

inline void VM::setCodeBudget(size_t bytes, const char* dir) {
  codeBudget_ = bytes;
  swapDir_ = dir ? dir : "";
  enforceCodeBudget(nullptr);
}

inline void VM::setCodeIdle(uint32_t uses, const char* dir) {
  codeIdle_ = uses;
  if (dir) swapDir_ = dir;
}

// Swaps out the code of every class not called for codeIdle_ calls and not on a frame.
inline void VM::swapIdleCode() {
  for (ClassInfo* c : classes_) {
    if (c->codeSwapped || c->codeBytes == 0) continue;
    if (useClock_ - c->lastUse > codeIdle_) swapOutCode(c);
  }
}

// Whether a method of `c` is on the frame list of any thread (its code is in use).
inline bool VM::classOnFrame(ClassInfo* c) {
  for (const Frame& f : frames_) {
    if (f.method->owner == c) return true;
  }
  for (JavaThread* t : threads_) {
    if (t == current_) continue;
    for (const Frame& f : t->frames) {
      if (f.method->owner == c) return true;
    }
  }
  return false;
}

inline bool VM::swapOutCode(ClassInfo* c) {
  FileSystem* fs = fileSystem();
  if (!fs || swapDir_.empty() || c->codeSwapped || c->codeBytes == 0 || classOnFrame(c)) return false;
  if (c->swapId == 0) c->swapId = nextSwapId_++;
  std::vector<uint8_t> blob;
  auto put32 = [&blob](uint32_t v) {
    for (int k = 0; k < 4; k++) blob.push_back(static_cast<uint8_t>(v >> (8 * k)));
  };
  auto put16 = [&blob](uint16_t v) {
    blob.push_back(static_cast<uint8_t>(v));
    blob.push_back(static_cast<uint8_t>(v >> 8));
  };
  for (MethodInfo* m : c->methods) {
    if (!m->hasCode) continue;
    put32(m->codeLength);
    blob.insert(blob.end(), m->code, m->code + m->codeLength);
    put32(m->excCount);
    for (uint16_t i = 0; i < m->excCount; i++) {
      put16(m->exc[i].startPc);
      put16(m->exc[i].endPc);
      put16(m->exc[i].handlerPc);
      put16(m->exc[i].catchType);
    }
  }
  std::string path = swapDir_ + "/c" + std::to_string(c->swapId) + ".code";
  int h = fs->open(path.c_str(), FileSystem::ModeWrite);
  if (h < 0) return false;
  bool ok = blob.empty() || fs->write(h, blob.data(), blob.size());
  fs->close(h);
  if (!ok) return false;
  for (MethodInfo* m : c->methods) {
    if (!m->hasCode) continue;
    codeFree(m->code);
    codeFree(m->exc);
    m->code = nullptr;
    m->exc = nullptr;
  }
  c->codeSwapped = true;
  codeResident_ -= c->codeBytes;
  evictions_++;
  return true;
}

inline bool VM::swapInCode(ClassInfo* c) {
  FileSystem* fs = fileSystem();
  if (!fs || !c->codeSwapped) return false;
  std::string path = swapDir_ + "/c" + std::to_string(c->swapId) + ".code";
  int64_t size = fs->length(path.c_str());
  if (size < 0) return false;
  std::vector<uint8_t> blob(static_cast<size_t>(size));
  int h = fs->open(path.c_str(), FileSystem::ModeRead);
  if (h < 0) return false;
  // Reads to the end: a read may return fewer bytes than asked.
  bool ok = true;
  size_t got = 0;
  while (ok && got < blob.size()) {
    int n = fs->read(h, blob.data() + got, blob.size() - got);
    if (n <= 0) {
      ok = false;
      break;
    }
    got += static_cast<size_t>(n);
  }
  fs->close(h);
  if (!ok) return false;
  size_t at = 0;
  auto get32 = [&blob, &at, &ok]() -> uint32_t {
    if (at + 4 > blob.size()) {
      ok = false;
      return 0;
    }
    uint32_t v = blob[at] | (blob[at + 1] << 8) | (blob[at + 2] << 16) | (static_cast<uint32_t>(blob[at + 3]) << 24);
    at += 4;
    return v;
  };
  auto get16 = [&blob, &at, &ok]() -> uint16_t {
    if (at + 2 > blob.size()) {
      ok = false;
      return 0;
    }
    uint16_t v = static_cast<uint16_t>(blob[at] | (blob[at + 1] << 8));
    at += 2;
    return v;
  };
  for (MethodInfo* m : c->methods) {
    if (!m->hasCode) continue;
    uint32_t len = get32();
    if (!ok || at + len > blob.size() || len != m->codeLength) return false;
    m->code = static_cast<uint8_t*>(codeAlloc(len ? len : 1));
    if (!m->code) return false;
    memcpy(m->code, blob.data() + at, len);
    at += len;
    uint32_t n = get32();
    if (!ok || n != m->excCount) return false;
    m->exc = static_cast<ExceptionEntry*>(codeAlloc(sizeof(ExceptionEntry) * (n ? n : 1)));
    if (!m->exc) return false;
    for (uint32_t i = 0; i < n; i++) {
      m->exc[i].startPc = get16();
      m->exc[i].endPc = get16();
      m->exc[i].handlerPc = get16();
      m->exc[i].catchType = get16();
    }
    if (!ok) return false;
  }
  c->codeSwapped = false;
  codeResident_ += c->codeBytes;
  reloads_++;
  return true;
}

// Evicts least recently used classes until the resident code fits the budget. `keep` (the
// class being loaded or called) is never evicted.
inline void VM::enforceCodeBudget(ClassInfo* keep) {
  if (codeBudget_ == 0) return;
  while (codeResident_ > codeBudget_) {
    ClassInfo* victim = nullptr;
    for (ClassInfo* c : classes_) {
      if (c == keep || c->codeSwapped || c->codeBytes == 0) continue;
      if (!victim || c->lastUse < victim->lastUse) victim = c;
    }
    if (!victim || !swapOutCode(victim)) return;
  }
}

// Makes the code of m's class resident (reading it back from its swap file if needed) and
// records the use. Returns false, with an exception pending, if the code cannot be read.
inline bool VM::ensureCode(MethodInfo* m) {
  ClassInfo* c = m->owner;
  c->lastUse = ++useClock_;
  if (codeIdle_ && (useClock_ & 255u) == 0) swapIdleCode();
  if (!c->codeSwapped) return true;
  if (!swapInCode(c)) return throwNew("java/lang/InternalError", "cannot read swapped code");
  enforceCodeBudget(c);
  return true;
}

}  // namespace TinyJVM
