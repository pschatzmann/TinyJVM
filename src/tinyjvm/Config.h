// TinyJVM configuration and platform hooks.
//
// Every tunable can be overridden by defining the macro before including
// TinyJVM.h, e.g. -DTJVM_HEAP_BYTES=(512*1024) in platformio.ini.
#pragma once

#include <stddef.h>
#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>

#include <chrono>

#if !defined(ARDUINO)
#include <unistd.h>
#endif

#if defined(ARDUINO)
#include <Arduino.h>
#endif

// PSRAM targets. Detection happens after Arduino.h so board macros are known.
//   ESP32 family: any ESP32 build (psramFound() decides at runtime).
//   RP2350:       arduino-pico defines RP2350_PSRAM_CS for boards with PSRAM.
#if defined(ESP32) || defined(ESP_PLATFORM)
#define TJVM_PSRAM_ESP32 1
#endif
#if defined(ARDUINO_ARCH_RP2040) && defined(RP2350_PSRAM_CS)
#define TJVM_PSRAM_PICO 1
#endif
#if defined(TJVM_PSRAM_ESP32) || defined(TJVM_PSRAM_PICO)
#define TJVM_PSRAM_TARGET 1
#endif

// ESP32 with PSRAM: malloc()/new requests of at least this many bytes are placed in PSRAM (smaller ones
// stay in internal RAM). The core's default is 4096, which leaves the many small allocations of the class
// metadata in internal RAM: a program with a few hundred classes fills it, and Wi-Fi and lwIP then fail
// with ESP_ERR_NO_MEM. The VM applies the limit when it is constructed and PSRAM is found; it is process
// wide (heap_caps_malloc_extmem_enable). Memory that must be internal (DMA, ISR, Wi-Fi) is requested with
// explicit capabilities and is not affected. -1 keeps the core's setting.
#ifndef TJVM_PSRAM_MALLOC_LIMIT
#define TJVM_PSRAM_MALLOC_LIMIT 0
#endif

// Keeps a function out of line: for the cold paths of the interpreter, whose buffers would otherwise be in the
// frame of execute(), which is on the C stack once per nested call.
#if defined(__GNUC__)
#define TJVM_NOINLINE __attribute__((noinline))
#else
#define TJVM_NOINLINE
#endif

// C++ exceptions are on (the ESP32 core and host compilers; some Arduino cores turn them off): an allocation
// that fails while a class is loaded then raises OutOfMemoryError in Java instead of aborting the program.
#if defined(__cpp_exceptions) || defined(__EXCEPTIONS)
#define TJVM_EXCEPTIONS 1
#endif

// The value stack (locals and operands of all frames) of the main thread, in 32-bit slots.
#ifndef TJVM_STACK_SLOTS
#define TJVM_STACK_SLOTS 2048
#define TJVM_STACK_SLOTS_DEFAULT 1  // not set by the sketch: a board with PSRAM gets TJVM_PSRAM_STACK_SLOTS
#endif

// Green threads: the value stack of each thread created with Thread.start(), in slots.
#ifndef TJVM_THREAD_STACK_SLOTS
#define TJVM_THREAD_STACK_SLOTS 512
#define TJVM_THREAD_STACK_SLOTS_DEFAULT 1
#endif
// Arrays of at least this many payload bytes (other than char[]) can be swapped out to files
// when array swapping is enabled with VM::setArraySwap().
#ifndef TJVM_LARGE_ARRAY_BYTES
#define TJVM_LARGE_ARRAY_BYTES 4096
#endif

// The number of backward branches and calls a green thread runs before the scheduler may switch.
#ifndef TJVM_TIME_SLICE
#define TJVM_TIME_SLICE 2000
#endif

// The maximum nesting of Java calls (frames). A call from Java to Java takes a frame record and value stack
// slots, not C stack (only calls through native code nest the interpreter on the C stack).
#ifndef TJVM_MAX_CALL_DEPTH
// Devices keep the call depth small (each frame takes RAM). Host builds have memory to spare, and the
// regex engine recurses once per character of its input, so they allow much deeper calls.
#if defined(__unix__) || defined(__APPLE__)
#define TJVM_MAX_CALL_DEPTH 2048
#else
#define TJVM_MAX_CALL_DEPTH 48
#define TJVM_MAX_CALL_DEPTH_DEFAULT 1  // not set by the sketch: a board with PSRAM gets TJVM_PSRAM_MAX_CALL_DEPTH
#endif
#endif

// A board with PSRAM (found when the VM is created) gets deeper stacks than the defaults above, which are
// sized for internal RAM: libraries such as Log4j and Logback call through far more than 48 methods. The
// value stacks are allocated with malloc, so they are in PSRAM (see TJVM_PSRAM_MALLOC_LIMIT). A value set by
// the sketch for TJVM_MAX_CALL_DEPTH, TJVM_STACK_SLOTS or TJVM_THREAD_STACK_SLOTS is kept.
#ifndef TJVM_PSRAM_MAX_CALL_DEPTH
#define TJVM_PSRAM_MAX_CALL_DEPTH 1024
#endif
#ifndef TJVM_PSRAM_STACK_SLOTS
#define TJVM_PSRAM_STACK_SLOTS 16384  // 64 KB
#endif
#ifndef TJVM_PSRAM_THREAD_STACK_SLOTS
#define TJVM_PSRAM_THREAD_STACK_SLOTS 4096  // 16 KB per thread
#endif

// Object heap limit (payload + headers). Objects go to PSRAM when available
// (see Psram.h); the default is larger on PSRAM-capable targets.
#ifndef TJVM_HEAP_BYTES
// A desktop build (TJVM_DESKTOP) has the memory of a host, like the PSRAM targets.
#if defined(TJVM_PSRAM_TARGET) || defined(TJVM_DESKTOP)
#define TJVM_HEAP_BYTES (4u * 1024u * 1024u)
#else
#define TJVM_HEAP_BYTES (256u * 1024u)
#endif
#endif

// Bytes of heap that may be allocated between two collections (minimum).
#ifndef TJVM_GC_MIN_STEP
#define TJVM_GC_MIN_STEP (16u * 1024u)
#endif

namespace TinyJVM {

typedef void* (*AllocFn)(size_t bytes);
typedef void (*FreeFn)(void* p);
typedef void (*OutputFn)(const char* s, size_t n);
typedef uint32_t (*MillisFn)(void);
typedef void (*DelayFn)(uint32_t ms);

inline void defaultOutput(const char* s, size_t n) {
#if defined(ARDUINO)
  Serial.write(reinterpret_cast<const uint8_t*>(s), n);
#else
  fwrite(s, 1, n, stdout);
#endif
}

// Wall-clock milliseconds since 1970 for System.currentTimeMillis(). Host builds use the system
// clock. A device has no real-time clock unless the sketch sets one, so it returns the time
// since boot, as millis() does.
// The time of day for System.currentTimeMillis (milliseconds since 1970). The ESP32 and the Arduino-Emulator (HOST)
// have the system clock: on the ESP32 it counts from 1970 at boot until it is set (SNTP, an RTC), so code can tell a
// valid time from one before 2001. Other Arduino cores have no clock: there it is the time since the start.
inline int64_t defaultWallMillis() {
#if defined(ARDUINO) && !defined(ESP32) && !defined(HOST)
  return static_cast<int64_t>(millis());
#else
  return std::chrono::duration_cast<std::chrono::milliseconds>(
             std::chrono::system_clock::now().time_since_epoch())
      .count();
#endif
}

inline uint32_t defaultMillis() {
#if defined(ARDUINO)
  return millis();
#else
  // Wall-clock time: sleeping threads must see time pass (CPU time does not advance).
  static const auto start = std::chrono::steady_clock::now();
  return static_cast<uint32_t>(std::chrono::duration_cast<std::chrono::milliseconds>(
                                   std::chrono::steady_clock::now() - start)
                                   .count());
#endif
}

inline void defaultDelay(uint32_t ms) {
#if defined(ARDUINO)
  delay(ms);
#else
  usleep(static_cast<useconds_t>(ms) * 1000u);
#endif
}

}  // namespace TinyJVM
