// Object heap with a non-moving mark-and-sweep garbage collector.
//
// Heap references stored in instance fields and arrays are scanned precisely
// (using the per-class reference maps). The interpreter stack holds untyped
// slots, so it is scanned conservatively: a slot keeps an object alive when
// its value equals the address of an allocated object.
#pragma once

#include <algorithm>
#include <vector>

#include "Types.h"

namespace TinyJVM {

/**
 * The object heap: allocates objects from a region and reclaims the unreachable ones with the mark-and-sweep collector.
 */
class Heap {
 public:
  typedef void (*RootFn)(void* ctx, Heap& heap);

  // The heap owns its objects: it cannot be copied, and it frees them when it is destroyed.
  Heap(const Heap&) = delete;
  Heap& operator=(const Heap&) = delete;
  ~Heap() { releaseAll(); }

  // Frees every object, live or not, running the finalize hook for each first.
  void releaseAll() {
    Object* o = objects_;
    while (o) {
      Object* next = o->gcNext;
      bool external = (o->pad & kArrayExternal) != 0;
      if (finalize_) finalize_(hookCtx_, o);
      if (external && o->rawData()) free_(o->rawData());
      free_(o);
      o = next;
    }
    objects_ = nullptr;
    used_ = 0;
    count_ = 0;
    markStack_.clear();
    address_.clear();
  }

  Heap(size_t limitBytes, AllocFn alloc, FreeFn release)
      : limit_(limitBytes),
        threshold_(limitBytes / 2),
        used_(0),
        count_(0),
        objects_(nullptr),
        alloc_(alloc),
        free_(release),
        rootFn_(nullptr),
        rootCtx_(nullptr) {}

  // Hooks for large arrays: `evict` runs after marking (the marked objects are live) and may
  // swap out arrays by calling adjustUsed(); `finalize` runs for every freed object before its
  // memory is released.
  typedef void (*EvictFn)(void* ctx, Heap& heap);
  typedef void (*FinalizeFn)(void* ctx, Object* o);
  void setArrayHooks(EvictFn evict, FinalizeFn finalize, void* ctx) {
    evict_ = evict;
    finalize_ = finalize;
    hookCtx_ = ctx;
  }
  void adjustUsed(ptrdiff_t delta) { used_ = static_cast<size_t>(static_cast<ptrdiff_t>(used_) + delta); }

  void setRoots(RootFn fn, void* ctx) {
    rootFn_ = fn;
    rootCtx_ = ctx;
  }

  void setLimit(size_t bytes) {
    limit_ = bytes;
    threshold_ = bytes / 2;
  }
  size_t limit() const { return limit_; }
  size_t used() const { return used_; }
  size_t objectCount() const { return count_; }
  uint32_t collections() const { return collections_; }

  // Allocates a zeroed object. Returns nullptr when the heap is exhausted
  // even after a collection. Collections only happen inside allocate(), so
  // callers must keep freshly allocated references reachable from a root
  // before allocating again.
  Object* allocate(ClassInfo* cls, size_t payloadBytes, bool isArray,
                   uint8_t elemType, uint32_t length) {
    size_t total = align(sizeof(Object) + payloadBytes);
    // Collect before giving up: garbage may be what fills the heap.
    if (used_ + total > threshold_ || used_ + total > limit_) collect();
    if (used_ + total > limit_) return nullptr;

    void* mem = alloc_(total);
    if (!mem) {
      collect();
      mem = alloc_(total);
      if (!mem) return nullptr;
    }
    memset(mem, 0, total);
    Object* o = static_cast<Object*>(mem);
    o->cls = cls;
    o->length = length;
    o->size = static_cast<uint32_t>(total);
    o->isArray = isArray ? 1 : 0;
    o->elemType = elemType;
    o->gcNext = objects_;
    objects_ = o;
    used_ += total;
    count_++;
    return o;
  }

  // Allocates an array whose payload (payloadBytes long) is kept apart from the header, so that
  // it can be swapped out. The header is accounted for, and the payload too.
  Object* allocateExternal(ClassInfo* cls, size_t payloadBytes, uint8_t elemType, uint32_t length) {
    size_t head = headerBytes();
    if (used_ + head + payloadBytes > threshold_ || used_ + head + payloadBytes > limit_) collect();
    if (used_ + head + payloadBytes > limit_) return nullptr;
    void* mem = alloc_(head);
    if (!mem) {
      collect();
      mem = alloc_(head);
      if (!mem) return nullptr;
    }
    uint8_t* payload = nullptr;
    if (payloadBytes) {
      payload = static_cast<uint8_t*>(alloc_(payloadBytes));
      if (!payload) {
        free_(mem);
        return nullptr;
      }
      memset(payload, 0, payloadBytes);
    }
    memset(mem, 0, head);
    Object* o = static_cast<Object*>(mem);
    o->cls = cls;
    o->length = length;
    o->size = static_cast<uint32_t>(head + payloadBytes);
    o->isArray = 1;
    o->elemType = elemType;
    o->pad = kArrayExternal;
    *reinterpret_cast<uint8_t**>(o + 1) = payload;
    o->gcNext = objects_;
    objects_ = o;
    used_ += o->size;
    count_++;
    return o;
  }

  // Gives a swapped-out array its payload back (the VM reads the bytes in). Never collects, so
  // it is safe to call from data().
  uint8_t* attachPayload(Object* o, size_t bytes) {
    void* mem = alloc_(bytes);
    if (!mem) return nullptr;
    *reinterpret_cast<uint8_t**>(o + 1) = static_cast<uint8_t*>(mem);
    used_ += bytes;
    return static_cast<uint8_t*>(mem);
  }
  // Frees the payload of an array that has been written out to disk.
  void dropPayload(Object* o, size_t bytes) {
    free_(o->rawData());
    *reinterpret_cast<uint8_t**>(o + 1) = nullptr;
    used_ -= bytes;
  }

  // Bytes of an array header with its payload pointer (the part that stays when swapped out).
  static size_t headerBytes() { return align(sizeof(Object) + sizeof(uint8_t*)); }

  // Visits every allocated object (live or not yet swept). For diagnostics.
  void forEachObject(void (*fn)(void* ctx, Object* o), void* ctx) {
    for (Object* o = objects_; o; o = o->gcNext) fn(ctx, o);
  }

  // Marks an object reachable (called from root callbacks).
  void markValue(Object* o) {
    if (o && !o->marked) {
      o->marked = 1;
      markStack_.push_back(o);
    }
  }

  // Conservatively marks every slot in [begin, end) whose value is the
  // address of a live object.
  void markConservative(const Slot* begin, const Slot* end) {
    for (const Slot* s = begin; s < end; s++) {
      Object* candidate = s->ref;
      if (candidate && isObjectAddress(candidate)) markValue(candidate);
    }
  }

  void collect() {
    collections_++;
    buildAddressIndex();
    if (rootFn_) rootFn_(rootCtx_, *this);
    drain();
    if (evict_) evict_(hookCtx_, *this);
    sweep();
    address_.clear();
    size_t next = used_ * 2;
    if (next < used_ + TJVM_GC_MIN_STEP) next = used_ + TJVM_GC_MIN_STEP;
    threshold_ = next < limit_ ? next : limit_;
  }

 private:
  static size_t align(size_t n) { return (n + 7u) & ~static_cast<size_t>(7u); }

  void buildAddressIndex() {
    address_.clear();
    address_.reserve(count_);
    for (Object* o = objects_; o; o = o->gcNext) address_.push_back(o);
    std::sort(address_.begin(), address_.end());
  }

  bool isObjectAddress(Object* p) const {
    return std::binary_search(address_.begin(), address_.end(), p);
  }

  void drain() {
    while (!markStack_.empty()) {
      Object* o = markStack_.back();
      markStack_.pop_back();
      ClassInfo* cls = o->cls;
      if (o->isArray) {
        if (o->elemType == T_REF) {
          Object** elems = reinterpret_cast<Object**>(o->data());  // reads a swapped array back
          for (uint32_t i = 0; i < o->length; i++) markValue(elems[i]);
        }
      } else if (cls) {
        Slot* f = o->fields();
        const std::vector<uint8_t>& map = cls->refMap;
        for (size_t i = 0; i < map.size(); i++) {
          if (map[i]) markValue(f[i].ref);
        }
      }
    }
  }

  void sweep() {
    Object** link = &objects_;
    while (*link) {
      Object* o = *link;
      if (o->marked) {
        o->marked = 0;
        link = &o->gcNext;
      } else {
        *link = o->gcNext;
        bool external = (o->pad & kArrayExternal) != 0;
        // A swapped-out array has no payload in memory, so only its header is accounted.
        size_t accounted = external && !o->rawData() ? headerBytes() : o->size;
        used_ -= accounted;
        if (finalize_) finalize_(hookCtx_, o);
        if (external && o->rawData()) free_(o->rawData());
        count_--;
        free_(o);
      }
    }
  }

  size_t limit_;
  size_t threshold_;
  size_t used_;
  size_t count_;
  Object* objects_;
  AllocFn alloc_;
  FreeFn free_;
  RootFn rootFn_;
  void* rootCtx_;
  uint32_t collections_ = 0;
  std::vector<Object*> markStack_;
  EvictFn evict_ = nullptr;
  FinalizeFn finalize_ = nullptr;
  void* hookCtx_ = nullptr;
  std::vector<Object*> address_;
};

}  // namespace TinyJVM
