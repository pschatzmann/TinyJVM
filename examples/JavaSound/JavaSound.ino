// Plays a Java program through javax.sound.sampled, on the I2S output of
// arduino-audio-tools. The VM's AudioSink is the I2SSink adapter below: it configures
// I2SStream for the format the Java program asks for and writes the PCM bytes to it.
//
// Requires the arduino-audio-tools library. Set the pins of your DAC or I2S amplifier
// in I2SSink::open().
#include <AudioTools.h>
#include <TinyJVM.h>
#include "JavaClasses.h"

using namespace audio_tools;

class I2SSink : public TinyJVM::AudioSink {
 public:
  bool open(float sampleRate, int bits, int channels, bool isSigned, bool bigEndian) override {
    // I2S carries signed little-endian samples.
    if (bigEndian || !isSigned) return false;
    I2SConfig cfg = i2s_.defaultConfig(TX_MODE);
    cfg.sample_rate = static_cast<int>(sampleRate);
    cfg.bits_per_sample = bits;
    cfg.channels = channels;
    // cfg.pin_bck = 26; cfg.pin_ws = 25; cfg.pin_data = 22;  // your board's I2S pins
    return i2s_.begin(cfg);
  }

  size_t write(const uint8_t* data, size_t len) override { return i2s_.write(data, len); }

  void close() override { i2s_.end(); }

 private:
  I2SStream i2s_;
};

I2SSink sink;
TinyJVM::VM vm;
TinyJVM::ArrayClassSource classes(kClassTable, kClassCount);

void setup() {
  Serial.begin(115200);
  TinyJVM::logging::setSink(TinyJVM::logging::serialSink);
  vm.addClassSource(&classes);
  TinyJVM::setAudioSink(&sink);
  if (vm.runStatic("Tone", "play")) Serial.println("tone done");
}

void loop() {}
