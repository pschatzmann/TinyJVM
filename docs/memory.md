# Memory

## Memory: where classes and objects live

A Java program has three kinds of data, and each has its own place:

| Data | Where | How |
|------|-------|-----|
| Class files (the compiled `.class` bytes, including the bytecode) | PROGMEM (flash), an SD card, or the network | Embedded with `java tools/Tools.java class2header`, or read through a class source |
| Bytecode of loaded classes (method code and exception tables) | Internal RAM (default), or PSRAM | `vm.setCodeInPsram(true)` selects PSRAM |
| Constant pools and class metadata | Internal RAM | Always |
| Objects (instances and arrays) | PSRAM when the board has it, otherwise internal RAM | Automatic |

The interpreter does not run bytecode from flash. When a class loads, its bytecode is copied into RAM or
PSRAM, and the interpreter runs that copy. Flash keeps the class file, and the copy is what runs.

Many microcontrollers have external PSRAM. It cannot run C++ code, because the CPU executes
instructions only from internal memory or flash, so C++ code stays in internal RAM or flash. PSRAM
can only hold data. Java bytecode is data to the interpreter, so it can be stored in PSRAM, and the
interpreter runs it from there.

See the section Object heap and PSRAM below for the backends, the placement switch and the
verified targets.

## Object heap and PSRAM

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
heap limit is 4 MB on PSRAM-capable targets and on the desktop build, and 256 KB elsewhere; change it with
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

## Garbage collector

- Mark-and-sweep, non-moving, triggered when the heap reaches its threshold, or when an allocation would exceed the limit.
- Instance fields and reference arrays are scanned precisely using per-class reference maps.
- The interpreter stack is scanned conservatively: a stale value can keep an object alive, never free a live one.
- Collections only happen inside allocation. Native code that allocates several objects must keep the
  earlier ones reachable (the built-in code does this with `VM::tempRoots_`).

## Code swapping (RAM to disk)

Optional. `vm.setCodeBudget(bytes, dir)` keeps at most `bytes` of bytecode in RAM. When a class
is loaded and the budget is exceeded, the code of the least recently used classes is written to
files in `dir` and freed; a call into such a class reads its code back. Only classes none of whose
methods is running are swapped, and the `ClassInfo`/`MethodInfo` records stay in RAM. The files
go through the installed `FileSystem` (`setFileSystem`), so on a device the SD card or flash
filesystem holds them. `vm.codeEvictions()` and `vm.codeReloads()` count the swaps.

`vm.setCodeIdle(uses, dir)` also swaps out the code of classes that have not run for `uses`
calls, even when the budget is not exceeded. Classes are looked up only when first referenced
(`FileClassSource` reads them from the filesystem on demand), so a class that is never used is
never read.

Classes can also be embedded as assembler (`--asm`, see [Hardware](hardware.md) for the
header and the sketch). `.incbin` is not used: Arduino does not pass the sketch's include path to
the assembler, so a relative path to the class files is not found; an absolute path works but
ties the source to one machine.

Array swapping is optional and off by default. `vm.setArraySwap(budget, dir, minBytes)` keeps at
most `budget` bytes of array payload in RAM. Arrays of at least `minBytes` (default
`TJVM_LARGE_ARRAY_BYTES`, 4096) other than `char[]` are written to files in `dir` by the collector
when the budget is exceeded, least recently used first, and read back on the next access.
Arrays referenced from the value stack or by a native temporary are never swapped out.
`vm.arrayEvictions()` and `vm.arrayReloads()` count the swaps. Because `data()` must return
contiguous elements, an array is swapped as a whole, not in blocks. The `HashMap` table is an
ordinary array and swaps like any other large one, while the entries stay in RAM. A collection
that holds reference arrays reads them back for marking, so each collection costs reads for
swapped reference arrays. Set the budget before allocating.

Not swapped: small objects on the heap (instances, strings, boxed values). The heap is a
non-moving mark-and-sweep heap whose objects are referenced by raw pointers from fields, the stack
and natives, so an object cannot be moved out without an indirection on every access.

