// Audio output for javax.sound.sampled (SourceDataLine).
//
// The VM does not drive any hardware. The application installs an AudioSink that
// plays the PCM bytes: on a device, a wrapper around an arduino-audio-tools stream
// (such as I2SStream) configured for the same format; on a host, the null sink
// below, which discards the samples.
//
//   class I2SSink : public TinyJVM::AudioSink { ... };
//   TinyJVM::setAudioSink(&sink);
#pragma once

#include <stddef.h>
#include <stdint.h>

namespace TinyJVM {

/**
 * Receives the PCM samples that a line of javax.sound.sampled writes. A device sink plays them (for example on an I2S output); the null sink discards them.
 */
class AudioSink {
 public:
  virtual ~AudioSink() {}

  // Prepares the output for this PCM format. Returns false when it cannot play it.
  virtual bool open(float sampleRate, int bits, int channels, bool isSigned, bool bigEndian) = 0;

  // Plays len bytes. Returns the number of bytes accepted (normally len).
  virtual size_t write(const uint8_t* data, size_t len) = 0;

  virtual void close() = 0;
};

/**
 * Discards the samples. Used on hosts (tests) when no other sink is installed.
 */
class NullAudioSink : public AudioSink {
 public:
  bool open(float, int, int, bool, bool) override { return true; }
  size_t write(const uint8_t*, size_t len) override { return len; }
  void close() override {}
};

namespace audio {
// The sink a host build starts with (TJVM_AUDIO_NULL_DEFAULT); devices start without one.
inline AudioSink* defaultSink() {
#ifdef TJVM_AUDIO_NULL_DEFAULT
  static NullAudioSink nullSink;
  return &nullSink;
#else
  return nullptr;
#endif
}
inline AudioSink*& sinkSlot() {
  static AudioSink* sink = defaultSink();
  return sink;
}
}  // namespace audio

// Installs the sink used by javax.sound.sampled (nullptr removes it).
inline void setAudioSink(AudioSink* sink) { audio::sinkSlot() = sink; }

inline AudioSink* audioSink() { return audio::sinkSlot(); }

}  // namespace TinyJVM
