# Code swapping (RAM to disk)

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

Classes can also be embedded as assembler (`--asm`, see [Arduino API](arduino-api.md) for the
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
