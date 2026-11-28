# Potential improvements

Known limits and the changes that would address them. None of them blocks the examples that run today.

## Named time zones and `java.time`

`java.util.Date`, `Calendar`, `TimeZone` and `SimpleDateFormat` work with fixed offsets (UTC, `GMT`, `GMT+hh:mm`) and do
not use `java.time`, so the NanoServer closure is 912 KB instead of 1.8 MB. The cost: named zones such as
`Europe/Berlin` (and daylight saving time) map to GMT. `String.format` with a date conversion (`%t`) still uses
`java.time` (`StringFormatter`), so a program that formats dates that way embeds it. `FileChannel.open` is not
provided (it reached `java.nio.file` and so `java.time`); `Files.newByteChannel` opens the same channels.

## Classes loaded by name from C++

The embedding follows the class references of the program's own class files. Classes that the VM loads by
name from C++ (the `findClass` and `invokeStatic` calls in `src/`) are not followed. The build tool embeds
`java/lang/CaseInsensitiveOrder`, which every program needs, and nothing else; the list is `RUNTIME_CLASSES` in
`java tools/Tools.java sketches`. Adding the regex or stream classes to the list would embed about 700 classes into
every sketch, so it should be a per-sketch decision, or the list should be generated from what each program uses.

## Class data from the SD card

A large program can keep its classes on an SD card and load them with `FileClassSource`, instead of
embedding them. `java tools/Tools.java sketches` already writes the class tree of each sketch (`build/classes`), which
can be copied to the card as it is.

## Dependency jars on devices

A dependency jar is embedded like the library classes. A per-sketch option to load the jar's classes from the
card, or a device class-path mechanism, would avoid the flash cost.

## Library gaps

- `java.util.HashMap` iteration order differs from the JDK for maps with many keys that share their low bits
  (see [Supported Java](supported-java.md)).
- `java.text.Normalizer` handles only ASCII text, so a non-ASCII SCRAM password fails (see [Tested libraries](supported-java.md)).
- The Arduino network backend applies no socket options, and binds the wildcard address only (see
  [Networking](networking.md)).

## Build and test

- The desktop GUI (`tjvm_ui`, option `TJVM_UI_DESKTOP`, off by default) has not been built here: it needs a TinyGPU
  checkout (`TJVM_TGPU_DIR`).
- Hardware: the sketches compile for the boards in [Build and flash](build-and-flash.md), but the ESP32 (WiFi, PSRAM),
  RP2040 and flashing paths have not been run on a board. The host tests do not cover board behavior.

## Newer class-file versions (Java 17 and 21)

The VM accepts class files up to major version 55 (Java 11). Newer programs need:

1. **Version gate and unknown attributes** (hours): raise the cap, and check that attributes the VM does not use
   (`PermittedSubclasses` for sealed classes, `Record`) are skipped.
2. **Records** (a day or two): add `java/lang/Record`, and the `ObjectMethods` bootstrap that javac uses for
   `toString`, `equals` and `hashCode`. Confirm which bootstrap javac emits for the case being supported.
3. **Pattern-matching `switch`** (a day or two): `SwitchBootstraps.typeSwitch` and `enumSwitch`, and `MatchException`.
4. **Library APIs** (the largest part, open-ended): a program compiled with `--release 17` or `21` links against
   the newer JDK API, so `List.of`, `Map.of`, `String.isBlank` or `Stream.toList` compile, and then fail at run
   time with `NoSuchMethodError` because the library is Java 8 based. Decide which subset to target.
5. **Tooling**: compile sketches and tests with `--release 17` or `21`, together with items 1 to 4.

Start with items 1 and 2 and one sample program that uses records, then measure what fails next.
