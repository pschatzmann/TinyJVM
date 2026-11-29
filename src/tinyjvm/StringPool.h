// The strings of the loaded classes, each kept once per VM: the constant pool texts, class, field and method
// names and descriptors. The same strings appear in almost every class ("Code", "()V", "java/lang/Object",
// "Ljava/lang/String;", ...): a program of 800 classes has about 90,000 of them, but only about 17,000 distinct.
// The strings are stored in large blocks (in PSRAM when the board has some, see TJVM_PSRAM_MALLOC_LIMIT), so a
// string costs no allocation of its own, and they are freed together with the VM.
#pragma once

#include <stdint.h>
#include <stdlib.h>
#include <string.h>

#include <new>
#include <vector>

#include "Config.h"

namespace TinyJVM {

/**
 * Interned, NUL terminated strings in blocks. A string is never changed or freed on its own: the pool frees all
 * of them when it is destroyed. owns() tells a pooled string from one allocated with malloc.
 */
class StringPool {
 public:
  StringPool() = default;
  StringPool(const StringPool&) = delete;
  StringPool& operator=(const StringPool&) = delete;
  ~StringPool() {
    for (Block& b : blocks_) free(b.data);
  }

  // The pooled copy of the n bytes at s (a string without NUL bytes, such as modified UTF-8). Out of memory:
  // std::bad_alloc when C++ exceptions are on, else null.
  char* intern(const char* s, size_t n) {
    if (table_.empty()) rehash(1024);
    uint32_t h = hash(s, n);
    size_t mask = table_.size() - 1;
    for (size_t i = h & mask;; i = (i + 1) & mask) {
      char* p = table_[i];
      if (!p) break;
      if (strncmp(p, s, n) == 0 && p[n] == 0) return p;
    }
    char* copy = store(s, n);
    if (!copy) return nullptr;
    if ((count_ + 1) * 4 > table_.size() * 3) rehash(table_.size() * 2);  // load factor at most 3/4
    insert(copy, h);
    count_++;
    return copy;
  }
  char* intern(const char* s) { return intern(s, strlen(s)); }

  // Whether p is a string of this pool.
  bool owns(const void* p) const {
    const char* c = static_cast<const char*>(p);
    for (size_t i = blocks_.size(); i-- > 0;) {
      if (c >= blocks_[i].data && c < blocks_[i].data + blocks_[i].used) return true;
    }
    return false;
  }

  size_t count() const { return count_; }
  // The memory of the pool: the blocks and the hash table.
  size_t bytes() const {
    size_t n = table_.size() * sizeof(char*);
    for (const Block& b : blocks_) n += b.size;
    return n;
  }

 private:
  static constexpr size_t kBlockSize = 16 * 1024;

  struct Block {
    char* data;
    size_t used;
    size_t size;
  };

  static uint32_t hash(const char* s, size_t n) {
    uint32_t h = 2166136261u;  // FNV-1a
    for (size_t i = 0; i < n; i++) h = (h ^ static_cast<uint8_t>(s[i])) * 16777619u;
    return h;
  }

  static void* allocOrThrow(size_t n) {
    void* p = malloc(n);
#if TJVM_EXCEPTIONS
    if (!p) throw std::bad_alloc();
#endif
    return p;
  }

  // A copy of the string in a block: the current one, a new one, or a block of its own for a long string.
  char* store(const char* s, size_t n) {
    size_t need = n + 1;
    if (need > kBlockSize / 4) {
      // a long string: a block of its own, before the current block (which stays the last one)
      char* data = static_cast<char*>(allocOrThrow(need));
      if (!data) return nullptr;
      memcpy(data, s, n);
      data[n] = 0;
      blocks_.insert(blocks_.empty() ? blocks_.end() : blocks_.end() - 1, Block{data, need, need});
      return data;
    }
    if (blocks_.empty() || blocks_.back().size - blocks_.back().used < need) {
      char* data = static_cast<char*>(allocOrThrow(kBlockSize));
      if (!data) return nullptr;
      blocks_.push_back(Block{data, 0, kBlockSize});
    }
    Block& b = blocks_.back();
    char* p = b.data + b.used;
    memcpy(p, s, n);
    p[n] = 0;
    b.used += need;
    return p;
  }

  void insert(char* p, uint32_t h) {
    size_t mask = table_.size() - 1;
    size_t i = h & mask;
    while (table_[i]) i = (i + 1) & mask;
    table_[i] = p;
  }

  void rehash(size_t size) {
    std::vector<char*> old;
    old.swap(table_);
    table_.assign(size, nullptr);
    for (char* p : old) {
      if (p) insert(p, hash(p, strlen(p)));
    }
  }

  std::vector<Block> blocks_;
  std::vector<char*> table_;  // open addressing, a power of 2 in size; null is a free slot
  size_t count_ = 0;
};

}  // namespace TinyJVM
