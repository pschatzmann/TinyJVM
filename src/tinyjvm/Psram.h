// PSRAM (external RAM) support for heap objects.
//
// Three backends, tried in this order for each allocation:
//   1. A user-supplied memory region managed by PsramArena
//      (Psram::setRegion) - works on any MCU with external RAM mapped into
//      the address space, and is what the host tests use.
//   2. Hardware PSRAM on ESP32 (ps_malloc, from the Arduino-ESP32 core).
//   3. Hardware PSRAM on RP2350 boards built with RP2350_PSRAM_CS
//      (pmalloc/__psram_free, from the arduino-pico core).
//   4. Internal RAM (malloc).
//
// Class metadata (ClassInfo, constant pools) is allocated with malloc/new. On ESP32 with PSRAM the VM
// lowers the size from which malloc uses PSRAM (TJVM_PSRAM_MALLOC_LIMIT, Psram::setMallocLimit), so the
// metadata of large programs does not exhaust internal RAM. Bytecode stays in internal RAM unless
// VM::setCodeInPsram(true) is called.
#pragma once

#include "Config.h"

#if defined(TJVM_PSRAM_ESP32)
#include "esp32-hal-psram.h"  // ps_malloc, psramFound
#include <esp_heap_caps.h>    // heap_caps_malloc_extmem_enable
#endif

#if defined(TJVM_PSRAM_PICO)
// Declared by the arduino-pico core (cores/rp2040/psram.h); C++ linkage.
void* __psram_malloc(size_t size);
void __psram_free(void* ptr);
#endif

namespace TinyJVM {

/**
 * First-fit allocator over a caller-supplied memory region. Free blocks are
 * kept in an address-ordered list and coalesced on free, so long-running
 * programs do not fragment the region permanently. Not thread-safe: the VM runs all
 * Java threads on one C++ thread, so only code that calls into the VM from several C++
 * threads needs its own lock.
 */
class PsramArena {
 public:
  PsramArena() : base_(nullptr), size_(0), head_(kEnd), used_(0) {}

  bool init(void* region, size_t bytes) {
    uintptr_t start = reinterpret_cast<uintptr_t>(region);
    uintptr_t aligned = (start + 7u) & ~static_cast<uintptr_t>(7u);
    size_t skip = static_cast<size_t>(aligned - start);
    if (!region || bytes <= skip + 2 * kHdr) return false;
    base_ = reinterpret_cast<uint8_t*>(aligned);
    size_ = (bytes - skip) & ~static_cast<size_t>(7u);
    Block* b = at(0);
    b->size = size_;
    b->next = kEnd;
    head_ = 0;
    used_ = 0;
    return true;
  }

  bool configured() const { return base_ != nullptr; }
  size_t capacity() const { return size_; }
  size_t used() const { return used_; }
  size_t freeBytes() const { return size_ - used_; }

  void* alloc(size_t n) {
    if (!base_ || n == 0 || n > size_) return nullptr;
    size_t need = align8(n) + kHdr;
    size_t prev = kEnd;
    size_t cur = head_;
    while (cur != kEnd) {
      Block* b = at(cur);
      if (b->size >= need) {
        size_t rest = b->size - need;
        size_t nextFree = b->next;
        if (rest >= kHdr + 8) {
          // Split: the tail stays free.
          size_t tail = cur + need;
          Block* t = at(tail);
          t->size = rest;
          t->next = nextFree;
          link(prev, tail);
          b->size = need;
        } else {
          // Use the whole block.
          link(prev, nextFree);
        }
        used_ += b->size;
        return base_ + cur + kHdr;
      }
      prev = cur;
      cur = b->next;
    }
    return nullptr;
  }

  bool contains(const void* p) const {
    const uint8_t* q = static_cast<const uint8_t*>(p);
    return base_ && q >= base_ + kHdr && q < base_ + size_;
  }

  void free(void* p) {
    if (!contains(p)) return;
    size_t off = static_cast<size_t>(static_cast<uint8_t*>(p) - base_) - kHdr;
    Block* b = at(off);
    used_ -= b->size;

    // Insert into the address-ordered free list.
    size_t prev = kEnd;
    size_t cur = head_;
    while (cur != kEnd && cur < off) {
      prev = cur;
      cur = at(cur)->next;
    }
    b->next = cur;
    link(prev, off);

    // Coalesce with the following block, then with the preceding one.
    if (cur != kEnd && off + b->size == cur) {
      Block* n = at(cur);
      b->size += n->size;
      b->next = n->next;
    }
    if (prev != kEnd && prev + at(prev)->size == off) {
      Block* pb = at(prev);
      pb->size += b->size;
      pb->next = b->next;
    }
  }

 private:
  struct Block {
    size_t size;  // total bytes including this header
    size_t next;  // offset of next free block (free blocks only)
  };
  static const size_t kEnd = static_cast<size_t>(-1);
  static const size_t kHdr = (sizeof(Block) + 7u) & ~static_cast<size_t>(7u);

  static size_t align8(size_t n) { return (n + 7u) & ~static_cast<size_t>(7u); }
  Block* at(size_t off) { return reinterpret_cast<Block*>(base_ + off); }
  void link(size_t prev, size_t target) {
    if (prev == kEnd) {
      head_ = target;
    } else {
      at(prev)->next = target;
    }
  }

  uint8_t* base_;
  size_t size_;
  size_t head_;
  size_t used_;
};

namespace Psram {

// Allocation backend tags stored in the 8-byte header of every heap block.
enum Backend : uint8_t { BACKEND_MALLOC = 0, BACKEND_REGION = 1, BACKEND_HW_PSRAM = 2 };

inline PsramArena& region() {
  static PsramArena arena;
  return arena;
}

// Uses `bytes` of memory starting at `base` for Java objects. Returns false
// if the region is too small. The memory must stay valid for the VM lifetime.
inline bool setRegion(void* base, size_t bytes) { return region().init(base, bytes); }

// True when hardware PSRAM is present on this build/board.
inline bool hardwareAvailable() {
#if defined(TJVM_PSRAM_ESP32)
  return psramFound();
#elif defined(TJVM_PSRAM_PICO)
  return true;  // a build with RP2350_PSRAM_CS only runs on boards that have it
#else
  return false;
#endif
}

// Human-readable name of where the heap currently allocates.
inline const char* activeBackendName() {
  if (region().configured()) return "external region";
  if (hardwareAvailable()) {
#if defined(TJVM_PSRAM_PICO)
    return "RP2350 PSRAM";
#else
    return "ESP32 PSRAM";
#endif
  }
  return "internal RAM";
}

// ESP32 with PSRAM: malloc()/new requests of at least `limit` bytes go to PSRAM, smaller ones to internal
// RAM (0: all of them to PSRAM). Process wide. Returns false when there is no hardware PSRAM, or on other
// targets, where it does nothing.
inline bool setMallocLimit(size_t limit) {
#if defined(TJVM_PSRAM_ESP32)
  if (!psramFound()) return false;
  heap_caps_malloc_extmem_enable(limit);
  return true;
#else
  (void)limit;
  return false;
#endif
}

inline void* allocHardware(size_t n) {
#if defined(TJVM_PSRAM_ESP32)
  return ps_malloc(n);
#elif defined(TJVM_PSRAM_PICO)
  return __psram_malloc(n);
#else
  (void)n;
  return nullptr;
#endif
}

}  // namespace Psram

// Allocates `bytes` with an 8-byte header recording which backend the block came from, so
// defaultHeapFree() can release it. With `preferPsram`, the external backends are tried first
// (the region, then hardware PSRAM); internal RAM is the fallback, and the only choice otherwise.
inline void* taggedAlloc(size_t bytes, bool preferPsram) {
  const size_t hdr = 8;
  uint8_t* raw = nullptr;
  uint8_t tag = Psram::BACKEND_MALLOC;

  if (preferPsram && Psram::region().configured()) {
    raw = static_cast<uint8_t*>(Psram::region().alloc(bytes + hdr));
    tag = Psram::BACKEND_REGION;
  }
  if (!raw && preferPsram && Psram::hardwareAvailable()) {
    raw = static_cast<uint8_t*>(Psram::allocHardware(bytes + hdr));
    tag = Psram::BACKEND_HW_PSRAM;
  }
  if (!raw) {
    raw = static_cast<uint8_t*>(malloc(bytes + hdr));
    tag = Psram::BACKEND_MALLOC;
  }
  if (!raw) return nullptr;
  raw[0] = tag;
  return raw + hdr;
}

// Heap allocator used by the VM: the external memory first, then internal RAM.
inline void* defaultHeapAlloc(size_t bytes) { return taggedAlloc(bytes, true); }

// Bytecode (the code and exception tables of methods). Internal RAM by default; with
// setCodeInPsram(true) it goes to PSRAM when there is some, and internal RAM otherwise. Only the
// interpreter reads it, so PSRAM is fine: the CPU can fetch instructions from it as data.
namespace Psram {
inline bool& codeInPsramFlag() {
  static bool on = false;
  return on;
}
}  // namespace Psram

inline void* codeAlloc(size_t bytes) { return taggedAlloc(bytes, Psram::codeInPsramFlag()); }

inline void defaultHeapFree(void* p) {
  if (!p) return;
  uint8_t* raw = static_cast<uint8_t*>(p) - 8;
  switch (raw[0]) {
    case Psram::BACKEND_REGION:
      Psram::region().free(raw);
      break;
#if defined(TJVM_PSRAM_PICO)
    case Psram::BACKEND_HW_PSRAM:
      __psram_free(raw);
      break;
#endif
    default:
      free(raw);  // malloc and ESP32 ps_malloc are both released by free()
      break;
  }
}

// Releases memory from codeAlloc() (and null is ignored).
inline void codeFree(void* p) { defaultHeapFree(p); }

/**
 * A standard allocator that places its memory like the object heap: in the PSRAM region or the hardware PSRAM
 * when there is some, else in internal RAM. For large buffers of the VM that are not Java objects, e.g.
 * std::vector<uint8_t, PsramAllocator<uint8_t>>.
 */
template <typename T>
struct PsramAllocator {
  using value_type = T;
  PsramAllocator() = default;
  template <typename U>
  PsramAllocator(const PsramAllocator<U>&) {}
  T* allocate(size_t n) { return static_cast<T*>(taggedAlloc(n * sizeof(T), true)); }
  void deallocate(T* p, size_t) { defaultHeapFree(p); }
  template <typename U>
  bool operator==(const PsramAllocator<U>&) const { return true; }
  template <typename U>
  bool operator!=(const PsramAllocator<U>&) const { return false; }
};

}  // namespace TinyJVM
