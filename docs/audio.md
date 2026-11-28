# Audio

`javax.sound.sampled` writes PCM to an `AudioSink` installed with `TinyJVM::setAudioSink()`
(`src/tinyjvm/Audio.h`). The VM drives no hardware itself. On a device the sink wraps an
arduino-audio-tools `I2SStream`, which plays the samples on an I2S DAC or amplifier:
`examples/JavaSound` (a Java square-wave generator, compiled for ESP32 and RP2350 with
arduino-audio-tools installed). On a host the null sink discards the samples, so tests can check the
line behavior without a sound card.

The sink decides which formats it accepts: its `open()` returns false for a format it cannot play, and the
line then fails with `LineUnavailableException`. The `JavaSound` example plays signed little-endian PCM
only, so a program must request that format.
