// The hardware of the Arduino API that Java code uses: digital and analog pins, SPI and
// I2C (Wire). Builds for an Arduino core use ArduinoCoreHal, which calls the core
// functions. Host builds use SimulatedHal: pins and buses are simulated in memory, so the
// Java programs run and their results can be tested. An application can install its own
// implementation (for example, for a board the core does not support).
#pragma once

#include <stddef.h>
#include <stdint.h>

#if defined(ARDUINO)
#include <Arduino.h>
#include <SPI.h>
#include <Wire.h>
#else
#include <unistd.h>
#include <chrono>
#endif

namespace TinyJVM {

/**
 * The Arduino API of Java (pins, analog input, SPI, I2C) on an Arduino build: it calls the core functions.
 */
class ArduinoHal {
 public:
  virtual ~ArduinoHal() {}

  // Digital and analog pins. Modes: 0 input, 1 output, 2 input with pull-up.
  virtual void pinMode(int pin, int mode) = 0;
  virtual void digitalWrite(int pin, int value) = 0;
  virtual int digitalRead(int pin) = 0;
  virtual int analogRead(int pin) = 0;
  virtual void analogWrite(int pin, int value) = 0;  // PWM
  virtual void analogReadResolution(int bits) = 0;
  virtual void analogWriteResolution(int bits) = 0;

  // Time.
  virtual uint32_t micros() = 0;
  virtual void delayMicroseconds(uint32_t us) = 0;

  // SPI: the default bus. Mode 0..3, order 1 = MSB first.
  virtual void spiBegin() = 0;
  virtual void spiEnd() = 0;
  virtual void spiSetFrequency(uint32_t hz) = 0;
  virtual void spiSetDataMode(int mode) = 0;
  virtual void spiSetBitOrder(int msbFirst) = 0;
  virtual int spiTransfer(int value) = 0;

  // I2C: the default bus (Wire).
  virtual void wireBegin() = 0;
  virtual void wireEnd() = 0;
  virtual void wireSetClock(uint32_t hz) = 0;
  virtual void wireBeginTransmission(int address) = 0;
  virtual void wireWrite(int value) = 0;
  // 0 on success, otherwise the error code of the transmission.
  virtual int wireEndTransmission() = 0;
  // Requests bytes from a device; returns how many are available to read.
  virtual int wireRequestFrom(int address, int quantity) = 0;
  virtual int wireAvailable() = 0;
  virtual int wireRead() = 0;
};

#if defined(ARDUINO)

// pinMode and digitalWrite with int arguments, as in the Arduino reference. The call is unqualified and made at
// namespace scope (not in the class, whose members of the same name would hide it), so it also finds the int
// overloads that cores built on ArduinoCore-API (the Arduino-Emulator) declare in namespace arduino (Compat.h).
inline void corePinMode(int pin, int mode) { pinMode(pin, mode); }
inline void coreDigitalWrite(int pin, int value) { digitalWrite(pin, value); }

// The Arduino core: the functions of the sketch API (pinMode, SPI, Wire, ...).
class ArduinoCoreHal : public ArduinoHal {
 public:
#if defined(ARDUINO_ARCH_RP2040) || defined(ARDUINO_ARCH_SAMD)
  // The RP2040 and SAMD cores declare the modes and levels as enums.
  void pinMode(int pin, int mode) override { ::pinMode(pin, static_cast<PinMode>(mode)); }
  void digitalWrite(int pin, int value) override { ::digitalWrite(pin, static_cast<PinStatus>(value)); }
#else
  void pinMode(int pin, int mode) override { corePinMode(pin, mode); }
  void digitalWrite(int pin, int value) override { coreDigitalWrite(pin, value); }
#endif
  int digitalRead(int pin) override { return ::digitalRead(pin); }
  int analogRead(int pin) override { return ::analogRead(pin); }
#if defined(ESP32)
  // The ESP32 core sets the PWM resolution per pin, so it is applied before each write.
  void analogWrite(int pin, int value) override {
    ::analogWriteResolution(pin, writeBits_);
    ::analogWrite(pin, value);
  }
#else
  void analogWrite(int pin, int value) override { ::analogWrite(pin, value); }
#endif
#if defined(ESP32) || defined(ARDUINO_ARCH_RP2040)
  void analogReadResolution(int bits) override { ::analogReadResolution(bits); }
#else
  void analogReadResolution(int) override {}
#endif
#if defined(ESP32)
  void analogWriteResolution(int bits) override { writeBits_ = bits; }
#elif defined(ARDUINO_ARCH_RP2040)
  void analogWriteResolution(int bits) override { ::analogWriteResolution(bits); }
#else
  void analogWriteResolution(int) override {}
#endif
  uint32_t micros() override { return ::micros(); }
  void delayMicroseconds(uint32_t us) override { ::delayMicroseconds(us); }

  void spiBegin() override { SPI.begin(); }
  void spiEnd() override { SPI.end(); }
  void spiSetFrequency(uint32_t hz) override { spiFrequency_ = hz; }
  void spiSetDataMode(int mode) override { spiMode_ = mode; }
  void spiSetBitOrder(int msbFirst) override { spiMsbFirst_ = msbFirst != 0; }
  int spiTransfer(int value) override {
    SPI.beginTransaction(SPISettings(spiFrequency_, spiMsbFirst_ ? MSBFIRST : LSBFIRST,
                                     static_cast<uint8_t>(spiMode_ == 1   ? SPI_MODE1
                                                          : spiMode_ == 2 ? SPI_MODE2
                                                          : spiMode_ == 3 ? SPI_MODE3
                                                                          : SPI_MODE0)));
    uint8_t reply = SPI.transfer(static_cast<uint8_t>(value));
    SPI.endTransaction();
    return reply;
  }

  void wireBegin() override { Wire.begin(); }
  void wireEnd() override { Wire.end(); }
  void wireSetClock(uint32_t hz) override { Wire.setClock(hz); }
  void wireBeginTransmission(int address) override { Wire.beginTransmission(address); }
  void wireWrite(int value) override { Wire.write(static_cast<uint8_t>(value)); }
  int wireEndTransmission() override { return Wire.endTransmission(); }
  int wireRequestFrom(int address, int quantity) override {
    return Wire.requestFrom(address, quantity);
  }
  int wireAvailable() override { return Wire.available(); }
  int wireRead() override { return Wire.read(); }

 private:
  int writeBits_ = 8;
  uint32_t spiFrequency_ = 1000000;
  int spiMode_ = 0;
  bool spiMsbFirst_ = true;
};

#else

/**
 * Host simulation. Outputs read back what was written; inputs are 0 unless set
 * with setInput(). SPI loops the bytes back. I2C writes are stored and read back in
 * order, then zeros (so a program can check the bytes it sent).
 */
class SimulatedHal : public ArduinoHal {
 public:
  static const int kPins = 64;

  void setInput(int pin, int value) {
    if (pin >= 0 && pin < kPins) input_[pin] = value;
  }

  void pinMode(int pin, int mode) override {
    if (valid(pin)) mode_[pin] = mode;
  }
  void digitalWrite(int pin, int value) override {
    if (valid(pin)) output_[pin] = value ? 1 : 0;
  }
  int digitalRead(int pin) override {
    if (!valid(pin)) return 0;
    return mode_[pin] == 1 ? output_[pin] : input_[pin];
  }
  int analogRead(int pin) override {
    int max = (1 << resolution_) - 1;
    if (!valid(pin)) return 0;
    return input_[pin] > max ? max : input_[pin];
  }
  void analogWrite(int pin, int value) override {
    if (valid(pin)) pwm_[pin] = value;
  }
  void analogReadResolution(int bits) override { resolution_ = bits; }
  void analogWriteResolution(int bits) override { writeResolution_ = bits; }

  uint32_t micros() override {
    static const auto start = std::chrono::steady_clock::now();
    return static_cast<uint32_t>(std::chrono::duration_cast<std::chrono::microseconds>(
                                     std::chrono::steady_clock::now() - start)
                                     .count());
  }
  void delayMicroseconds(uint32_t us) override { usleep(us); }

  void spiBegin() override {}
  void spiEnd() override {}
  void spiSetFrequency(uint32_t) override {}
  void spiSetDataMode(int) override {}
  void spiSetBitOrder(int) override {}
  int spiTransfer(int value) override { return value & 0xFF; }

  void wireBegin() override {}
  void wireEnd() override {}
  void wireSetClock(uint32_t) override {}
  void wireBeginTransmission(int address) override {
    address_ = address;
    sent_ = 0;
  }
  void wireWrite(int value) override {
    if (sent_ < kBuffer) buffer_[sent_++] = static_cast<uint8_t>(value);
  }
  int wireEndTransmission() override {
    // The simulated devices acknowledge every address.
    return 0;
  }
  int wireRequestFrom(int, int quantity) override {
    if (quantity < 0) quantity = 0;
    received_ = quantity > kBuffer ? kBuffer : quantity;
    readPos_ = 0;
    return received_;
  }
  int wireAvailable() override { return received_ - readPos_; }
  int wireRead() override {
    if (readPos_ >= received_) return -1;
    int i = readPos_++;
    return i < sent_ ? buffer_[i] : 0;
  }

 private:
  static const int kBuffer = 32;

  static bool valid(int pin) { return pin >= 0 && pin < kPins; }

  int mode_[kPins] = {};
  int output_[kPins] = {};
  int input_[kPins] = {};
  int pwm_[kPins] = {};
  int resolution_ = 10;
  int writeResolution_ = 8;
  int address_ = 0;
  int sent_ = 0;
  int received_ = 0;
  int readPos_ = 0;
  uint8_t buffer_[kBuffer] = {};
};

#endif  // ARDUINO

namespace hal_detail {
inline ArduinoHal& defaultHal() {
#if defined(ARDUINO)
  static ArduinoCoreHal core;
  return core;
#else
  static SimulatedHal simulated;
  return simulated;
#endif
}
inline ArduinoHal*& slot() {
  static ArduinoHal* hal = &defaultHal();
  return hal;
}
}  // namespace hal_detail

// Installs the hardware used by the Java Arduino API (nullptr restores the default).
inline void setArduinoHal(ArduinoHal* hal) { hal_detail::slot() = hal ? hal : &hal_detail::defaultHal(); }

inline ArduinoHal& arduinoHal() { return *hal_detail::slot(); }

}  // namespace TinyJVM
