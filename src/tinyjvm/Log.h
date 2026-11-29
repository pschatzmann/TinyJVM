// Diagnostics of the VM: messages about failures that the Java program does not see as exceptions
// (a class that cannot be loaded, an uncaught exception in a thread, an array swap that cannot be read back).
//
// The messages go to a sink, a function the sketch can set. The host writes them to stderr by default;
// an Arduino build writes nothing until the sketch installs one, so the sketch's own Serial output is not mixed
// with them. TJVM_LOG_LEVEL sets how much is compiled in (the default keeps errors only): a message above the
// level is not formatted at all.
//
//   TinyJVM::logging::setSink([](TinyJVM::logging::Level l, const char* text) { Serial.println(text); });
#pragma once

#include <stdarg.h>
#include <stdio.h>

// 0: nothing, 1: errors, 2: + warnings, 3: + info, 4: + debug.
#ifndef TJVM_LOG_LEVEL
#define TJVM_LOG_LEVEL 1
#endif

namespace TinyJVM {
namespace logging {

enum Level : int { kError = 1, kWarning = 2, kInfo = 3, kDebug = 4 };

// Receives one formatted message (without a newline).
typedef void (*SinkFn)(Level level, const char* text);

// The host default: the message on stderr, on its own line.
inline void stderrSink(Level level, const char* text) {
  (void)level;
  fprintf(stderr, "%s\n", text);
}

#if defined(ARDUINO)
// The Arduino default for sketches: the message on the Serial port, on its own line.
inline void serialSink(Level level, const char* text) {
  (void)level;
  Serial.println(text);
}
#endif

inline SinkFn& sinkSlot() {
  static SinkFn fn =
#if defined(ARDUINO)
      nullptr;
#else
      &stderrSink;
#endif
  return fn;
}

// Replaces the sink; nullptr discards the messages.
inline void setSink(SinkFn fn) { sinkSlot() = fn; }

inline SinkFn sink() { return sinkSlot(); }

// Formats a message (at most 191 bytes are kept) and passes it to the sink.
inline void emit(Level level, const char* fmt, ...) {
  char text[192];
  va_list ap;
  va_start(ap, fmt);
  vsnprintf(text, sizeof(text), fmt, ap);
  va_end(ap);
  if (SinkFn fn = sinkSlot()) fn(level, text);
}

}  // namespace logging
}  // namespace TinyJVM

#define TJVM_LOG(level, ...)                                  \
  do {                                                        \
    if ((level) <= TJVM_LOG_LEVEL) TinyJVM::logging::emit((level), __VA_ARGS__); \
  } while (0)

#define TJVM_LOG_ERROR(...) TJVM_LOG(TinyJVM::logging::kError, __VA_ARGS__)
#define TJVM_LOG_WARNING(...) TJVM_LOG(TinyJVM::logging::kWarning, __VA_ARGS__)
#define TJVM_LOG_INFO(...) TJVM_LOG(TinyJVM::logging::kInfo, __VA_ARGS__)
#define TJVM_LOG_DEBUG(...) TJVM_LOG(TinyJVM::logging::kDebug, __VA_ARGS__)
