# Object heap and PSRAM

Java objects (instances and arrays) live in the object heap. Class metadata and
constant pools always stay in internal RAM. The bytecode of a class (the method code
and exception tables) is placed by a switch, `vm.setCodeInPsram(true)`: off by default,
it keeps the bytecode in internal RAM, which is faster to read; on, it puts the bytecode
of the classes loaded from then on in the PSRAM backends below, and in internal RAM when
there is no PSRAM.

Only the Java bytecode can run from PSRAM. C++ code cannot: the CPU executes instructions
only from internal memory or flash. The interpreter reads bytecode as data, so it works
from PSRAM. Code swapping (`setCodeBudget`) writes bytecode to files and reads it back into
memory chosen by the setting at that time, so a class may come back in a different place.

Each allocation tries these backends in order:

1. A region you give to `TinyJVM::Psram::setRegion(buffer, size)` (any memory, e.g. external SPI RAM)
2. Hardware PSRAM on ESP32 (`ps_malloc`, when `psramFound()`)
3. Hardware PSRAM on RP2350 boards built with `RP2350_PSRAM_CS` (`pmalloc`)
4. Internal RAM (`malloc`)

`TinyJVM::Psram::activeBackendName()` tells you which one is in use. The default
heap limit is 4 MB on PSRAM-capable targets and 256 KB elsewhere; change it with
`vm.setHeapLimit(bytes)`.

Compile-time knobs (define before including `TinyJVM.h`):
`TJVM_HEAP_BYTES`, `TJVM_STACK_SLOTS`, `TJVM_MAX_CALL_DEPTH`, `TJVM_GC_MIN_STEP`.

Verified status:
- ESP32-S3 with PSRAM (`esp32:esp32:esp32s3:PSRAM=enabled`, arduino-esp32 4.0.0): `examples/PsramHeap` and `examples/HelloJava` build and link.
- RP2350 with PSRAM (`rp2040:rp2040:generic_rp2350:psramcs=GPIO0`, arduino-pico 6.4.0): `examples/PsramHeap` builds and links.
- `examples/JavaSound` builds for ESP32 and RP2350 with arduino-audio-tools installed (compile only; no audio hardware was driven).
- The PSRAM code path itself runs on the host through the region backend (see tests).
- Not verified on hardware in this repository.

Note that the RP2040 (original Pico) has no PSRAM. Its build uses internal RAM.
