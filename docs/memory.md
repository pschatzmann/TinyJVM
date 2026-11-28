# Memory: where classes and objects live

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

See [Object heap and PSRAM](heap-and-psram.md) for the backends, the placement switch and the
verified targets.
