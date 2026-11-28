# Supported Java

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
