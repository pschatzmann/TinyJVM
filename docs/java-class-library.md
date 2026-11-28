# Java class library

`lib/java/` is the Java class library that TinyJVM programs run against. It is written in Java 8 and
compiled with `javac --release 8`, so the same source works on a PC and on a device. Only the JDK
signatures are provided, so code compiled against the real JDK runs unchanged. Behavior is checked
against the JDK in `test/java/ClassLibTest.java` and `test/java/MathApiTest.java`.

## API reference

The classes of `java.lang`, `java.util` (with its subpackages), `java.io`, `java.net`, `java.text` and
`java.security` are documented in the [Javadoc API reference](https://pschatzmann.github.io/TinyJVM/api/).
The other packages are:

| Package | Provided |
|---------|----------|
| `java.nio` | The buffers (`ByteBuffer`, `CharBuffer`, `IntBuffer`, `LongBuffer`, `ShortBuffer`, `FloatBuffer`, `DoubleBuffer`), `ByteOrder`, and `Charset` encoding and decoding |
| `java.nio.file` | `Files`, `Path` and related types, built on `java.io` |
| `java.math` | `BigInteger`, `BigDecimal`, `MathContext`, `RoundingMode` (Apache Harmony, unmodified; see [THIRD_PARTY.md](../THIRD_PARTY.md)) |
| `java.time` | The `java.time` types (ThreeTen-Backport, renamed to the `java.time` packages, BSD-3-Clause) |
| `java.beans`, `java.sql` | Property change support, and the `java.sql` types used by the PostgreSQL driver |
| `javax.net`, `javax.net.ssl` | `SocketFactory`, `SSLSocket` and `SSLSocketFactory` over TLS 1.3 with TinyTLS (see [Networking](networking.md)) |
| `javax.crypto` | `Mac` and `SecretKeyFactory` (PBKDF2 over HMAC) |
| `javax.sound.sampled` | `AudioFormat`, `AudioSystem.getSourceDataLine` and `SourceDataLine`, which play PCM through an `AudioSink` (see [Hardware](hardware.md)) |

## Embedding only the classes a program uses

Devices embed only the classes a program reaches, not the whole library. The full library is about 1 MB of
compiled classes, which is 76% of the 1.3 MB app partition of an ESP32-S3 sketch. The sketch build
(`java tools/Tools.java sketches`, see [Build and flash](build-and-flash.md)) does this for each sketch.
By hand:

```sh
java tools/Tools.java classes --out build/classlib   # compile the library
javac --release 8 -cp build/classlib -d build/app MyProgram.java   # compile your program
java tools/Tools.java embed-app --classpath build/app --classpath build/classlib \
    --entry MyProgram --namespace App -o MyProgram_classes.h
```

`MyProgram_classes.h` defines `App::source()`; pass it to `vm.addClassSource()`. A program that only uses
`System.out` needs no library classes at all. A program the size of `MathApiTest` embeds 66 classes (611 KB of
flash on ESP32-S3, against 998 KB for the full library).

`--keep PREFIX` adds classes that are loaded by name at run time (`Class.forName`), such as the URL protocol
handlers under `org/apache/harmony/luni/internal/net/www/protocol/`.

Each class is in its own section of the generated header, so a program that does not use a class does not
link it. Include one of these headers in one translation unit only, because the class tables are static.

## Named time zones

`java.time` loads the IANA time-zone data (about 110 KB of flash) only when a named zone such as
`ZoneId.of("Europe/Paris")` is used. Enable it with `-DTJVM_WITH_TZDB`. Loading the rules needs about 300 KB of
live heap on a 64-bit host (measured; 384 KB runs the test). Fixed offsets (`ZoneOffset`, `UTC`) need no data.
The older date classes map named zones to GMT (see [Potential improvements](improvements.md)).

## Limits

- **Streams** (`Stream`) are lazy, so `Stream.iterate` and `Stream.generate` can be infinite when a short-circuiting
  operation (`limit`, `findFirst`, `anyMatch`) ends them. `sorted` reads all its input first. `IntStream` is still eager
  and finite. `Collectors` provides `toList`, `toSet`, `toMap`, `toCollection`, `counting`, `joining` and
  `collectingAndThen`.
- **References** (`java.lang.ref`) are strong: the collector never clears them, so code that relies on weak or
  soft references being cleared under memory pressure does not behave as on the JDK.
- **`String.format`** covers `%s %S %d %x %X %o %f %e %E %c %b %h %n %%` and the date and time conversions
  `%t`/`%T` on `long`, `Date`, `Calendar` and `java.time` values, with width, precision, flags and argument indexes.
- **`java.text`** has no `Collator` or `BreakIterator`.
- **`java.util.Calendar` and `GregorianCalendar`** are a subset over fixed offsets.
- **`java.nio`**: the typed buffer views (`asIntBuffer`, `asLongBuffer`, ...) are not provided; `asReadOnlyBuffer` is. File
  channels come from `RandomAccessFile.getChannel()`. `FileChannel.open`, memory mapping, `transferTo`/`transferFrom` and
  `truncate` are not provided.

Open items and their plans are listed in [Potential improvements](improvements.md).
