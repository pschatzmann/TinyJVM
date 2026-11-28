# Java class library

`lib/java/` is an open-source Java class library that runs on TinyJVM. It is written in
Java 8 and compiled with `javac --release 8`, so the same source works on a PC and on
the device. It provides:

- `java.util`: `ArrayList`, `HashMap`, `Arrays` (`sort`, `toString`, `fill`, `equals`),
  and the `Iterator`, `Collection`, `List` and `Map` interfaces
- `java.lang`: `Integer`, `Long`, `Boolean`, `Character`, `Comparable`, `Iterable`, `NumberFormatException`

Only the JDK signatures are provided, so code compiled against the real JDK runs unchanged.
Behavior is checked against the JDK in `test/java/ClassLibTest.java`.

Devices embed only the classes a program uses. The full library is about 1 MB of compiled classes,
which is 76% of the 1.3 MB app partition of an ESP32-S3 sketch. The sketch build
(`java tools/Tools.java sketches`, see [Arduino API](arduino-api.md)) does this for each sketch; by hand:

```sh
java tools/Tools.java classes --out build/classlib   # compile the library
javac --release 8 -cp build/classlib -d build/app MyProgram.java   # compile your program
java tools/Tools.java embed-app --classpath build/app --classpath build/classlib \
    --entry MyProgram --namespace App -o MyProgram_classes.h
```

`MyProgram_classes.h` defines `App::source()`; pass it to `vm.addClassSource()`. A
`System.out`-only program needs no library classes at all, and a `MathApiTest`-sized program
embeds 66 classes (611 KB of flash on ESP32-S3, against 998 KB for the full library).
`--keep PREFIX` adds classes loaded by name at run time (`Class.forName`), such as the URL
protocol handlers under `org/apache/harmony/luni/internal/net/www/protocol/`.

Each class is in its own section, so a program that does not use a class does not link it: a
sketch that only reads `kClassCount` is the same size with either header. The `.S` file is part
of the TinyJVM library, so Arduino assembles it in every sketch that uses the library (about 0.7 s
on a laptop).

Include one of these headers in one translation unit only, since the class tables are static.

`java.math` (`BigInteger`, `BigDecimal`, `MathContext`, `RoundingMode`) is the Apache Harmony
implementation, vendored unmodified (see [THIRD_PARTY.md](../THIRD_PARTY.md)).

Also covered now: most of `java.net` (`URI`, `URL` parsing, `URLEncoder`/`URLDecoder`,
`Socket`, `ServerSocket`, `InetAddress` name resolution on the network backend, see [Networking](networking.md)), the `java.io` streams,
`java.util` collections and `java.util.regex` (Harmony), `java.time` (ThreeTen-Backport,
renamed to the `java.time` packages, BSD-3-Clause), and single-threaded `java.util.concurrent`
classes. Plus `Objects`, `StringBuffer`, `Locale` (minimal) and the Java 8 interfaces.

`java.time` loads the IANA time-zone data (about 110 KB of flash) only when a named zone such as
`ZoneId.of("Europe/Paris")` is used. Enable it with `-DTJVM_WITH_TZDB` in the build flags. The older date classes
(`java.util.Date`, `Calendar`, `TimeZone`, `java.text.SimpleDateFormat`) do not use `java.time`: they work with fixed
offsets (UTC, `GMT`, `GMT+hh:mm`), and a named zone such as `Europe/Berlin` is GMT there (see
[Potential improvements](improvements.md)).
Loading the zone rules needs about 300 KB of live heap on a 64-bit host (measured; 384 KB runs
the test). Objects are smaller on 32-bit ESP32, so the device figure should be lower, but that is
not measured yet. Rule blobs are read from flash when first used. Fixed offsets (`ZoneOffset`, `UTC`)
need no data.

`java.util.stream` is an eager subset: `Stream` operations run over a list, and `Collectors` has
`toList`, `toSet`, `toCollection`, `counting`, `joining` and `collectingAndThen`. Infinite streams are
not supported. `java.lang.ref` references are strong (the collector never clears them).

`String.format` covers `%s %S %d %x %X %o %f %e %E %c %b %h %n %%` and the date and time conversions
`%t`/`%T` (`%tY %tm %td %tH %tM %tS %tL %tp %tB %tb %tA %ta %tF %tT %tD %tr %tj ...`, on `long`, `Date`,
`Calendar` and `java.time` values), with width, precision, flags and argument indexes. `EnumSet` and
`EnumMap` are provided. `java.util.Calendar` and `GregorianCalendar` are a subset over fixed offsets.

`java.text`: `Format`, `NumberFormat`, `DecimalFormat` (the usual patterns, percent, exponent, grouping,
half-even rounding), `ChoiceFormat`, `MessageFormat` (numbers, dates and choices), `DateFormat` and
`SimpleDateFormat` (formatting and parsing with the usual letters), `FieldPosition`, `ParsePosition` and
`ParseException`. Not provided: `Collator`, `Normalizer`, `BreakIterator`, locale data other than US English.

`java.nio`: the buffers `ByteBuffer`, `CharBuffer`, `IntBuffer`, `LongBuffer`, `ShortBuffer`, `FloatBuffer`
and `DoubleBuffer` (the JDK 8 methods, typed accessors with byte order, read-only buffers), `ByteOrder`,
and `Charset` encode and decode. Buffer views (`asIntBuffer`) and channels are not provided.

`java.io` files: `File`, `FileInputStream`, `FileOutputStream`, `RandomAccessFile`, `FileReader` and
`FileWriter`, through the installed `FileSystem` (the POSIX one on hosts; a device installs its SD or flash
filesystem with `TinyJVM::setFileSystem`). `java.nio.file` is not provided.

`NavigableMap` and `NavigableSet` are provided for `TreeMap` and `TreeSet`; the range views they return are copies.

`javax.net.ssl` (`SSLSocket`, `SSLSocketFactory`) connects over TLS 1.3 with TinyTLS (see
[TLS](tls.md) below). `javax.sound.sampled` (`AudioFormat`, `AudioSystem.getSourceDataLine`,
`SourceDataLine`) plays PCM through an `AudioSink` (see [Audio](audio.md) below).

Not in the library yet: HTTP connections (`URL.openConnection`), `java.nio.file`, executors and
locks in `java.util.concurrent`, serialization, and the `Collator`/`Normalizer` parts of `java.text`.
