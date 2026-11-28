# Tests

The host test suite is built with CMake and runs with CTest:

```sh
cmake -S . -B build
cmake --build build
ctest --test-dir build --output-on-failure
```

- Behavior tests added for the newer APIs: `ReflectionTest` (fields, methods, constructors, boxing,
  `InvocationTargetException`), `TlsTest` (refused and silent servers; no internet needed),
  `SoundFormatTest` (`AudioFormat`, expected output from the JDK) and `SoundLineTest` (a line on the null sink,
  expected output written by hand).
- Java behaviour tests added with the library changes: `DateFormatTest` (formatting, parsing and calendar arithmetic at
  fixed offsets), `SecureRandomTest` (the entropy source), `SocketOptionsTest` (options and the listen backlog), and
  `NetFixTest`, and `StreamInfiniteTest` (lazy and infinite streams); their expected output is the JDK's.
- `tjvm_unit` checks the PSRAM arena (allocation, coalescing, exhaustion), modified UTF-8, descriptor parsing and the GC,
  and the class-tree root of `FileClassSource`.
- `tjvm_net_arduino` (`net.arduino`) checks the Arduino network backend (`-DTJVM_NET_ARDUINO`) with mock WiFi-style
  classes over POSIX sockets; see [Networking](networking.md).
- Every `test/java/<Name>.java` with a `main()` becomes these CTest tests automatically:
  `java.<Name>` (default), `java.<Name>.gc` (64 KB heap, forces frequent collections),
  `java.<Name>.psram` (objects allocated from a static region managed by `PsramArena`),
  `java.<Name>.closure` (the program runs from only the classes it reaches, see `java tools/Tools.java check-closure`),
  `java.<Name>.swap` (code swapping to disk), `java.<Name>.idle` (idle code swapping), `java.<Name>.arrswap`
  (array swapping), and `java.<Name>.jar` / `java.<Name>.jar-stored` (the program classes packaged as deflated
  or stored JARs). Each swap variant has its own swap directory. The file-I/O tests share the working directory,
  so they are marked to run one at a time.
- `java.CodecTest.maven` loads commons-codec from a local Maven-layout repository through `MavenClassSource`.
- Jar tests run real open-source libraries on TinyJVM. `test/jars/<Name>.java` is compiled against
  the library jar, then run with that jar loaded: `jar.<Name>` and `jar.<Name>.psram`. The programs cover
  commons-codec 1.17.1 (Base64, Hex), commons-lang3 3.17.0 (`StringUtils`, `ArrayUtils`, `NumberUtils`,
  `BooleanUtils`), jsoup 1.18.1 (HTML parsing, CSS selection, `Jsoup.clean`), jackson-core 2.17.2
  (the streaming JSON API) and NanoHTTPD 2.3.1 (request routing and response writing, run on the
  calling thread through `HTTPSession`; the socket server itself is covered by `NanoServerTest`). The jars are downloaded
  from Maven Central at configure time and checked against their SHA-1, then cached in `build/test/jars`.
  Without network access the jar tests are not registered and CMake prints a warning.
  The expected outputs are from the reference JDK running the same code with the same jars.

  Gson (POJO serialization and deserialization) runs. Jackson is covered by jackson-core (the streaming API) and
  by `JacksonDatabindTest` (databind with annotations, generics and the tree model); the XML module is not covered. The `Thread` API is supported (see [Threads](supported-java.md)), so NanoHTTPD's
  `start()` server runs on green threads too.

  Apache Commons and Guava: `IoTest`, `IoStreamTest`, `IoFilesTest`, `CsvTest` and `CsvPrinterTest` (commons-io and
  commons-csv), and `GuavaCollectTest`, `GuavaStringTest`, `GuavaBaseTest`, `GuavaHashTest` and
  `GuavaCacheTest` (Guava). The full list of libraries and their status is in
  [Tested libraries](supported-java.md).

  The JDK classes these needed were added to the class library: `java.util.stream.BaseStream` (`Stream`
  extends it), `BufferedReader.lines()`, `Stream.forEachOrdered`, `Iterable.spliterator()`,
  `java.io.UncheckedIOException`, the `java.nio.file` types (built on `java.io`),
  `java.util.concurrent` `TimeUnit`, `Callable`, `Future`, `Executor`, `ConcurrentLinkedQueue`,
  `locks` (`ReentrantLock`, `Condition`, `LockSupport`), the field updaters of the atomic classes,
  `java.util.zip.CRC32`, `Boolean` parsing, `Math.ceil`, and `Arrays` copies with a target class.

  The Log4j API (`Log4jTest`, without Log4j Core) needed `String.replaceAll`/`replaceFirst`/`split`
  through `java.util.regex`, `System.getProperties` and `getenv`, the class resource lookups, a minimal
  `java.lang.invoke`, `ConcurrentSkipListSet` and `ReentrantReadWriteLock`, and the array covariance fix
  in the VM (`Enum[]` accepts `Color[]`). The call-depth limit of host builds is higher (2048), because
  the regex engine recurses once per input character. `ServiceResourceTest` (log4j-api) checks class path
  resources (`ClassLoader.getResources`, `URL.openStream`) and `ServiceLoader` providers against the JDK. `Log4jCoreTest` runs
Log4j Core with a configuration built in code (a console appender, the root logger and a logger with its own level),
against the JDK output. `JUnitBasicTest` and `JUnitFeaturesRun` run JUnit 4.13.2 (with Hamcrest) and print the results of the
runner and of every test event. `JUnitBasicTest` has one test that fails on purpose.
`CodecFullTest` (commons-codec: digests, HMAC, Base32, streams, the URL, Q and B codecs and the phonetic encoders) and
`LogbackTest` (logback 1.5.12 with a list appender).

`PgTest` runs the PostgreSQL JDBC driver (42.7.4) against a server on `127.0.0.1:55432`. It is off by
default, because it needs the server. To run it, start a PostgreSQL server with the user `postgres`
and the password `tjvm`, then configure with the option:

```sh
docker run -d --name tjvm-pg -e POSTGRES_PASSWORD=tjvm -e POSTGRES_HOST_AUTH_METHOD=md5 \
  -p 127.0.0.1:55432:5432 postgres:16-alpine
cmake -S . -B build -DTJVM_POSTGRES_TESTS=ON
cmake --build build
ctest --test-dir build -R PgTest
```
`Log4jPropertiesTest` writes a `log4j2.properties` file in the working
directory and loads it through `log4j.configurationFile`.

- Expected outputs (`<Name>.expected`) were produced by running the same classes on a
  reference JVM. `NativeBindingTest.expected` is hand-written because it depends on the C++ binding.

Adding a test is just adding a `.java` file (and optionally its `.expected`); CMake picks it up at configure time.
