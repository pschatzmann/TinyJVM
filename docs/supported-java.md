# Supported Java and libraries

## Supported Java

- Class files of Java 8 to 11 (version 52 to 55); the `invokedynamic` string concatenation of Java 9+
  (`StringConcatFactory.makeConcatWithConstants`) is supported, the other bootstraps are not
- All Java 8 bytecodes except `jsr`/`ret` (never emitted by javac since Java 6)
- Lambdas and method references (`invokedynamic` with `LambdaMetafactory`, as javac emits them for Java 8),
  including constructor references and boxing/unboxing of the functional interface arguments
- Classes, inheritance, interfaces with default methods, static initializers, exceptions with `finally`
- Primitive arrays, reference arrays, multi-dimensional arrays
- Built-in classes: `Object`, `String` (including `format`, `matches` and the charset overloads), `StringBuilder`,
  `System` (`out`, `err`, `arraycopy`, `currentTimeMillis`, `nanoTime`, `identityHashCode`), `PrintStream`,
  `Math` (subset, including `nextUp`, `nextDown` and `nextAfter`), `Class` (names, reflection queries, `forName`, `cast`), `Thread.sleep`, `Runnable`, and the
  common exception classes

Reflection: `Class.getDeclaredFields/Methods/Constructors`, `getField`, `getMethod`, `getConstructor`
and their `getDeclared*` forms, `Field.get/set` (with the primitive accessors), `Method.invoke`,
`Constructor.newInstance`, `Modifier`, and `Class.getEnumConstants`.

Streams: `Stream` is lazy, so `Stream.iterate` (both forms) and `Stream.generate` can be infinite when a
short-circuiting operation (`limit`, `findFirst`, `anyMatch`) ends them; `sorted` reads its input first. `IntStream`
is eager and finite. The `Collectors` that are provided are listed in [Java class library](java-class-library.md).

Annotations are read from the class files (runtime-visible ones): `Class`, `Field`, `Method` and
`Constructor` have `getAnnotation`, `isAnnotationPresent` and `getAnnotations`, `Executable` has
`getParameterAnnotations`, and element defaults (`AnnotationDefault`) apply. The annotation objects are
made by the VM from the stored values (`src/tinyjvm/detail/Annotations.h`); this takes RAM for each annotated
class, so a device that does not use annotations should not load the classes that have them.

Generic signatures: `Class.getGenericInterfaces`, `getGenericSuperclass`, `getTypeParameters`, and the generic types
of fields and methods (`Field.getGenericType`, `Method.getGenericReturnType`, `getGenericParameterTypes`) return
`ParameterizedType`, `TypeVariable`, `WildcardType` and `GenericArrayType` objects built from the signatures.
Type variables are named but not linked to the declarations they come from.

Method handles: `MethodHandles.lookup()` finds static, virtual and constructor methods (`findStatic`,
`findVirtual`, `findConstructor`), `bindTo` binds leading arguments, `invoke` and `invokeExact` call them with
the call site's arguments as they are (no conversions: the call site must match the method's types), and
`LambdaMetafactory.metafactory` makes lambda factories.

Digests and HMAC (`MessageDigest` with MD5, SHA-1, SHA-256 and SHA-512, computed exactly; `javax.crypto.Mac` with the
Hmac variants of them). Other classes the libraries need (JUnit 4 runs, logback, `LinkedBlockingQueue`, `LongAdder`, `Module`, `CountDownLatch`, `Thread` groups and `Thread.State`, `Files.createTempDirectory`, `Properties.store`): `java.util.concurrent` executors (`Executors`, `ThreadPoolExecutor` with daemon
threads by default, `FutureTask`), `java.beans` property change events, `java.text.DateFormatSymbols`, `ServiceLoader`
(providers of `META-INF/services` resources), `ClassLoader` resource lookups, `NetworkInterface` (none) and
`InetAddress.getLocalHost` (the loopback name).

`HashMap`, `HashSet` and `LinkedHashMap` use the JDK's bucket layout (hash spreading, entries appended to their
bucket, order kept on resize). Their iteration order matches the JDK for the cases tested (string and small integer
keys, removals, enum names); it does not match for maps with many keys that collide in their low bits (for example
`Integer` keys that are multiples of 65537), where the JDK's order is not reproduced yet.

For the PostgreSQL JDBC driver: `Socket.connect` to a host name, socket options (applied on the BSD-socket
backend, see [Networking](networking.md)), `javax.crypto.SecretKeyFactory` with PBKDF2 over HMAC, `java.util.Timer`
and `TimerTask` (a thread per timer), `java.lang.management.ManagementFactory` (heap limits only), `StrictMath` (the
functions of `Math`), and `java.text.Normalizer` (ASCII text only: other text throws `UnsupportedOperationException`).

`SecureRandom` draws its numbers from the platform's entropy source: `/dev/urandom` on the host, `esp_fill_random`
on the ESP32, or a source a sketch registers with `TinyJVM::builtins::setEntropySource`. Without a source it throws
`IllegalStateException`. `getInstance` answers for `NativePRNG` and `DEFAULT` and refuses other names with
`NoSuchAlgorithmException`.

Stack traces: a throwable records the frames of its thread when it is created (also the exceptions the VM raises),
with the source file and line from the class files. `getStackTrace`, `printStackTrace` (with `Caused by:` and
`... n more`) and `Thread.getStackTrace` of the current thread use them. The trace is cut to the innermost 1024
frames. `Thread.getThreadGroup` is the group `main`. Shutdown hooks run one after another when the program
ends (the host runner does this; on a device the sketch never ends). `Throwable.addSuppressed` and `initCause`
keep their values. `System.setProperty` and `clearProperty` change the properties that `System.getProperty` and
`getProperties` report. `user.dir` is the working directory of a host build (and `/` on a device without one), so
`File.getAbsolutePath` resolves relative names. A `PrintStream` made from an `OutputStream` writes to that stream.

Not included: `invokedynamic` with other bootstrap methods (`StringConcatFactory`, which javac emits
for `--release 9` and later, and `altMetafactory`), bytecode verification (classes are trusted once
parsed). Javac `--release 8` string concatenation uses `StringBuilder`, which is supported.

## Threads

Java threads are green threads inside the interpreter (`src/tinyjvm/detail/Threads.h`). They
run one at a time on the thread that drives the VM, need no RTOS, and work on every board.

- `Thread` (`start`, `join`, `sleep`, `yield`, `interrupt`, `isAlive`, `currentThread`), `synchronized`
  methods and blocks, and `Object.wait`/`notify`/`notifyAll` behave as in the JDK.
- Threads switch when they sleep, wait, join or block on a monitor, and every few thousand
  backward branches and calls (`TJVM_TIME_SLICE`). Each started thread has a value stack of
  `TJVM_THREAD_STACK_SLOTS` slots.
- A thread that blocks inside a native call, or inside class initialization, is waited for
  from a nested scheduler: the other threads still run, but this thread cannot be switched out
  until the call returns.
- Host programs: `main` returns after every thread has finished. On a device, call
  `vm.pumpThreads()` from `loop()` so the other threads run between calls into Java.
- Not provided yet: daemon threads (every thread is waited for), `ThreadGroup`, uncaught-exception
  handlers and `Thread.State`; `java.util.concurrent` executors, locks and latches are not provided.

## Tested libraries

These third-party libraries run on TinyJVM in the host test suite (CTest). Each one is a real release
jar, downloaded at configure time from Maven Central and checked against its published SHA-1. A test
program calls the library, and its output is compared with the output of the same program on a
reference JDK (`test/jars/<Name>.expected`). Every jar test also runs with the objects and the bytecode
in the PSRAM region (`.psram` variants).

| Library | Version | Test programs | Status |
|---------|---------|---------------|--------|
| commons-codec | 1.17.1 | `CodecTest` (Base64, Hex), `CodecFullTest` (MD5, SHA-1/256/512, HMAC, Base32, streams, URL, Q and B codecs, Soundex, Metaphone, Double Metaphone, Caverphone); also loaded from a Maven repository (`CodecTest.maven`) | passes |
| commons-lang3 | 3.17.0 | `LangTest` (`StringUtils`, `ArrayUtils`, `NumberUtils`, `BooleanUtils`), `LangFullTest` (camel-case splitting, `StringUtils` editing, `ArrayUtils` edits, `EnumUtils`, `ClassUtils`, `CharUtils`, `ObjectUtils`, `Range`, tuples, `EqualsBuilder`/`HashCodeBuilder`/`ToStringBuilder`/`CompareToBuilder`, `Fraction`, escaping, `WordUtils`, `Validate`) | passes |
| commons-io | 2.16.1 | `IoTest` (`FilenameUtils`, in-memory `IOUtils`, `HexDump`), `IoStreamTest` (`readLines`, `toByteArray`), `IoFilesTest` (`BOMInputStream`, `CountingInputStream`, `TeeOutputStream`, `ByteOrderMark`, the reader and writer adapters, and `FileUtils` on a directory: write, read, copy, sizes, listing, delete) | passes; `FileChannel.map` is not covered (see below) |
| commons-csv | 1.11.0 | `CsvTest` (parser: quoting, headers, TSV, comments), `CsvPrinterTest` (printer); needs commons-io and commons-codec | passes |
| jsoup | 1.18.1 | `JsoupTest` (HTML parsing, CSS selection, `Jsoup.clean`) | passes |
| jackson-core and databind | 2.17.2 (with jackson-annotations 2.17.2) | `JacksonTest` (streaming JSON API), `JacksonDatabindTest` (beans with `@JsonProperty` and `@JsonIgnore`, enums, nested collections, `TypeReference`, the tree model, pretty printing, a parse error) | passes |
| Gson | 2.11.0 | `GsonTest` (POJO serialization and deserialization) | passes |
| NanoHTTPD | 2.3.1 | `NanoTest` (request routing and responses), `NanoServerTest` (a request over a real socket); `examples/NanoServer` | passes |
| Guava | 33.3.1-jre (with failureaccess 1.0.2) | `GuavaCollectTest` (immutable collections, `Ordering`, `Multimap`, `Multiset`, `BiMap`, `Table`, `Range`), `GuavaStringTest` (`Joiner`, `Splitter`, `Strings`, `CharMatcher`, `CaseFormat`, `Ints`), `GuavaBaseTest` (`Optional`, `Objects`, `Preconditions`, `Verify`, `IntMath`, `Longs`), `GuavaHashTest` (`Hashing`, `Equivalence`), `GuavaCacheTest` (`CacheBuilder`, `LoadingCache`) | passes |
| Log4j API and Core | 2.23.1 | `Log4jTest` (API: levels, parameterised messages, markers and the thread context), `Log4jCoreTest` (a logger configuration built in code, a console appender, the loggers and their levels), `Log4jPropertiesTest` (a `log4j2.properties` file found through `log4j.configurationFile`), `ServiceResourceTest` (the service providers and the resources of the jars) | passes; see Known gaps for what is not covered |
| JUnit | 4.13.2 (with Hamcrest 1.3) | `JUnitBasicTest` (assertions, `expected`, the runner's results), `JUnitFeaturesRun` (`@Before`/`@After`, `@BeforeClass`/`@AfterClass`, `TemporaryFolder`, `assertThrows`, `Assume`, `@Ignore`, `@Test(timeout)`, Hamcrest matchers, `Parameterized`, and a listener that prints every test event) | passes |
| Logback | 1.5.12 (with slf4j-api 2.0.16 and logback-core 1.5.12) | `LogbackTest`: a logger with its appender (a list appender, so the output has no timestamps), the levels and the formatted messages; the SLF4J provider is found through `META-INF/services` | passes |
| Apache HttpClient | 4.5.14 (with httpcore 4.4.16 and commons-logging 1.2) | `HttpClientTest`: a GET and a POST through the default client to a server the test starts on a `ServerSocket` (a thread answers both requests): status, headers, entity text. The HTTP connection, the request entities and the default TLS and proxy setup run; no network access is needed | passes |
| javax.servlet API | 4.0.1 | `ServletTest`: a servlet (`HttpServlet` with `doGet` and `doPost`, the 405 response of an unsupported method, the init parameters) run on mock requests and responses. The API interfaces have no implementation in the jar, so the test implements them with stubs generated from the signatures; the mocks override the methods the servlet uses | passes |
| jcodec | 0.2.5 | `JcodecTest`: pictures (create, copy, fill, planes), the H.264 encoder (an IDR and a P frame, sizes and checksums of the bitstream); no file or AWT access | passes |
| PostgreSQL JDBC | 42.7.4 | `PgTest`: connect with SCRAM authentication, `isValid`, a query with rows, a prepared statement with bound parameters, a server error (SQLSTATE and message), close. It needs a PostgreSQL server on `127.0.0.1:55432`, so it is registered only with `-DTJVM_POSTGRES_TESTS=ON` (see [Tests](tests.md)) | passes against PostgreSQL 16 |

### Known gaps

- **File access through `java.nio.file`**: built on `java.io` and the file mode. Paths, `Files` (reading,
  writing, copying, moving, creating, deleting, listing, walking, byte channels, times, and POSIX and DOS
  permissions) work. Owners and groups, symbolic links, file stores, and the ACL view are not provided: they
  give `null` or throw `UnsupportedOperationException`.
- **Memory-mapped files**: `FileChannel.map` is not provided (the VM has no memory mapping). `FileChannel.open` is not
  provided either: `Files.newByteChannel` opens the same channels. The charset
  decoder enforces the malformed-input action for UTF-8; the encoder and the other charsets do not (their
  malformed and unmappable input is replaced).
- **Parking**: `LockSupport` keeps a permit per thread (an `unpark` before a `park` is not lost), but a parked
  thread without a permit sleeps briefly and checks again, instead of waiting for the signal.
- **Service providers and resources**: `ServiceLoader` finds the providers listed in `META-INF/services`
  resources of the class path, and `ServiceLoader.stream()` gives them as `Provider`s. `ClassLoader` and
  `Class.getResource` find the resources of jars and directories (the URLs use the `tinyjvm` protocol).
  Resources of a Maven artifact count only once it is loaded.
- **Log4j Core**: the logger, the appenders, the layouts, the plugins and the configuration files work (see the
  Log4j row). Not covered: JMX (disabled with `log4j2.disable.jmx`, as on a device without it), and the
  timestamps of the default pattern (the tests use a pattern without one).
- **Jackson databind**: the bean, collection, enum, tree and generic type bindings work. The XML module
  (`javax.xml`, `org.w3c.dom`) is not provided, so XML types and their deserializers are not available.
- **PostgreSQL JDBC**: the driver's connection, SCRAM and MD5 authentication, queries and prepared statements
  run. TLS connections (`sslmode` other than `disable`) are not tested. The driver's shaded SASLprep
  uses `java.text.Normalizer`, which only handles ASCII text. The usernames and passwords of the tests are
  ASCII; a non-ASCII password throws `UnsupportedOperationException` instead of failing the SCRAM proof silently.
- **SecureRandom**: the numbers come from the platform's entropy source. On a board, that source must be
  registered (`TinyJVM::builtins::setEntropySource`) or `SecureRandom` throws. `getInstance` accepts `NativePRNG` and
  `DEFAULT` only.

### Adding a library

1. Add its jar to `TJVM_LIBRARY_JARS` in `test/CMakeLists.txt` with its Maven path and SHA-1
   (take the SHA-1 from the `.sha1` file next to the jar on Maven Central).
2. Write the test program in `test/jars/<Name>.java`, using in-memory APIs where possible.
3. Compile it against the jar and run it on a reference JDK; save the output as `test/jars/<Name>.expected`.
4. Register it in `TJVM_JAR_TEST_PROGRAMS` (several jars are joined with `+`).
5. If it needs a JDK class the VM does not have, add the class under `lib/java`, or list the gap above.
   Changes under `lib/java` are compiled by the test build and by `java tools/Tools.java sketches`; no header needs
   regenerating.

See [Tests](tests.md) for how the suite runs.

