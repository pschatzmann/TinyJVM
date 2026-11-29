// Array swapping (optional, enabled with VM::setArraySwap). Large arrays, other than char[],
// are allocated with their payload apart from the header. When the payloads in RAM exceed the
// budget, the collector writes the least recently used ones to files (through the installed
// FileSystem) and frees them. data() reads a swapped array back on its next access.
//
// An array is never swapped out while a value stack slot, a temporary root or a pinned object
// refers to it, so raw pointers that natives obtained from data() stay valid until they return.
// Arrays are swapped as a whole: data() must return contiguous elements, so residency is per
// array, and the file holds the payload in one piece.
#pragma once

#include <cstdlib>

namespace TinyJVM {

inline void VM::setArraySwap(size_t budget, const char* dir, size_t minBytes) {
  arrayBudget_ = budget;
  arraySwapDir_ = dir ? dir : "";
  arrayMinBytes_ = minBytes;
  if (!budget) return;
  heap_.setArrayHooks(&VM::evictArraysThunk, &VM::finalizeArrayThunk, this);
  arrayFaultHook() = &VM::faultArrayThunk;
  arrayFaultCtx() = this;
}

inline void VM::evictArraysThunk(void* ctx, Heap& h) { static_cast<VM*>(ctx)->evictArrays(h); }
inline void VM::finalizeArrayThunk(void* ctx, Object* o) { static_cast<VM*>(ctx)->finalizeArray(o); }
inline uint8_t* VM::faultArrayThunk(void* ctx, Object* o) {
  return static_cast<VM*>(ctx)->faultArray(o);
}

inline void VM::collectArrayCandidate(void* ctx, Object* o) {
  if (o->marked && (o->pad & kArrayExternal) && o->rawData()) {
    static_cast<VM*>(ctx)->arrayCandidates_.push_back(o);
  }
}

// Objects that natives or the interpreter may reference directly: every value stack slot,
// temporary root and pinned object. Stack slots are scanned conservatively, as the GC does.
inline void VM::collectPins(std::unordered_set<Object*>& pins) {
  auto addRange = [&pins](const Slot* begin, const Slot* end) {
    for (const Slot* s = begin; s < end; s++) {
      if (s->ref) pins.insert(s->ref);
    }
  };
  addRange(stack_, stackTop_);
  for (JavaThread* t : threads_) {
    if (t != current_) addRange(t->stack, t->stackTop);
  }
  for (Object* o : tempRoots_) pins.insert(o);
  for (Object* o : pinned_) pins.insert(o);
}

// Clock eviction, run by the collector after marking: the first pass gives recently used
// arrays (data() sets kArrayAccessed) a second chance, the second evicts until the budget holds.
inline void VM::evictArrays(Heap& h) {
  if (arrayBudget_ == 0 || arrayResident_ <= arrayBudget_) return;
  std::unordered_set<Object*> pins;
  collectPins(pins);
  arrayCandidates_.clear();
  h.forEachObject(&VM::collectArrayCandidate, this);
  for (int pass = 0; pass < 2 && arrayResident_ > arrayBudget_; pass++) {
    for (Object* o : arrayCandidates_) {
      if (arrayResident_ <= arrayBudget_) break;
      if (!o->rawData()) continue;  // already swapped out in the first pass
      if (o->pad & kArrayAccessed) {
        o->pad &= static_cast<uint8_t>(~kArrayAccessed);
        continue;
      }
      if (pins.count(o)) continue;
      swapOutArray(o, arrayRecords_[o], h);
    }
  }
  arrayCandidates_.clear();
}

inline bool VM::swapOutArray(Object* o, ArrayRecord& r, Heap& h) {
  FileSystem* fs = fileSystem();
  if (!fs || arraySwapDir_.empty()) return false;
  std::string path = arraySwapDir_ + "/a" + std::to_string(r.id) + ".arr";
  int handle = fs->open(path.c_str(), FileSystem::ModeWrite);
  if (handle < 0) return false;
  bool ok = fs->write(handle, o->rawData(), r.bytes);
  fs->close(handle);
  if (!ok) return false;
  h.dropPayload(o, r.bytes);
  r.swapped = true;
  arrayResident_ -= r.bytes;
  arrayEvictions_++;
  return true;
}

// Reads a swapped array back into RAM. Called from data(), so it must not collect: the
// caller may hold references that are not on a value stack.
inline uint8_t* VM::faultArray(Object* o) {
  auto it = arrayRecords_.find(o);
  if (it == arrayRecords_.end() || !it->second.swapped) return nullptr;
  ArrayRecord& r = it->second;
  FileSystem* fs = fileSystem();
  std::string path = arraySwapDir_ + "/a" + std::to_string(r.id) + ".arr";
  uint8_t* p = heap_.attachPayload(o, r.bytes);
  int handle = (fs && p) ? fs->open(path.c_str(), FileSystem::ModeRead) : -1;
  // A read may return fewer bytes than asked (card and flash drivers do): keep reading to the end.
  bool ok = handle >= 0;
  size_t got = 0;
  while (ok && got < r.bytes) {
    int n = fs->read(handle, p + got, r.bytes - got);
    if (n <= 0) {
      ok = false;
      break;
    }
    got += static_cast<size_t>(n);
  }
  if (handle >= 0) fs->close(handle);
  if (!ok) {
    // The swap file is gone or the heap is exhausted, and the VM cannot go on: say why, then stop.
    TJVM_LOG_ERROR("array swap: cannot read %s back (%u bytes); the swap file is missing or the heap is exhausted",
                   path.c_str(), static_cast<unsigned>(r.bytes));
    abort();
  }
  fs->remove(path.c_str());
  r.swapped = false;
  arrayResident_ += r.bytes;
  arrayReloads_++;
  return p;
}

// Called for every object the collector frees: forgets the record and deletes the swap file.
inline void VM::finalizeArray(Object* o) {
  auto it = arrayRecords_.find(o);
  if (it == arrayRecords_.end()) return;
  if (it->second.swapped) {
    FileSystem* fs = fileSystem();
    if (fs) fs->remove((arraySwapDir_ + "/a" + std::to_string(it->second.id) + ".arr").c_str());
  } else {
    arrayResident_ -= it->second.bytes;
  }
  arrayRecords_.erase(it);
}

}  // namespace TinyJVM
