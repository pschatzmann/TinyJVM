# Loading classes

| Source | Use |
|---|---|
| `ArrayClassSource` | classes compiled into flash (`java tools/Tools.java class2header`) |
| `FileClassSource<FS>` | `.class` files on SD, LittleFS, SPIFFS (`FS` = your filesystem object) |
| `CallbackClassSource` | anything else, e.g. an HTTP download |
| `vm.defineClass(bytes, len)` | raw bytes already in memory |
| `JarLoader` | a JAR (or ZIP) archive in memory or in a file: its classes, resources and `Main-Class` |

Sources are consulted in order. A class is loaded on first use.

```cpp
#include <SD.h>
TinyJVM::FileClassSource<fs::SDFS> sdSource(SD);   // the root is /classes/
vm.addClassSource(&sdSource);
```

The class tree on disk is the layout the build produces: a class is at the root followed by its internal
name, so `java/lang/Integer` is `<root>java/lang/Integer.class`. The root is the directory of the tree, and it
defaults to `/classes/`; a root without the trailing `/` gets one. A program on the card therefore needs only
the tree, copied with its folders:

```
SD:/classes/java/lang/Integer.class
SD:/classes/arduino/Arduino.class
SD:/classes/Blink.class
```

The host has the same tree in `bin/classes` (the library) and in
`examples/<Sketch>/build/classes` (a sketch). The host runner `tjvm_runner` uses `bin/classes` when no
`--classes` directory is given, so a program in that tree runs without naming it.

### JAR archives

`TinyJVM::JarLoader` opens an application archive, so one file can carry all the classes of a
program. It reads the archive from a byte array (flash or PSRAM) or from a file of an Arduino
filesystem, and reads only the parts it needs (the central directory and the entries it loads).
Deflated and stored entries are both supported.

```cpp
#include <SD.h>
TinyJVM::JarLoader jar(SD.open("/app.jar"));    // or JarLoader(kAppJar, sizeof(kAppJar))
if (!jar.valid()) Serial.println(jar.error());
jar.attach(vm);                                  // the classes are loaded on first use
jar.runMain(vm);                                 // Main-Class from META-INF/MANIFEST.MF
```

- `has(name)`, `entries()`, `read(name, data, len)` and `readText(name, text)` give access to the
  resources of the archive (for example configuration files).
- `manifestAttribute(key)` and `mainClass()` read the main section of the manifest.
- The archive must outlive the loader; the loader must outlive the VM.
- Host builds: `tjvm_runner --jar app.jar --jar-main` runs the Main-Class of a JAR.

## Maven repositories

`MavenClassSource` (`src/tinyjvm/Maven.h`) loads classes from the jars of a Maven repository, when a
class is first needed. The artifacts are registered in advance, with the package prefix of their
classes; the jar of an artifact is loaded on the first class name that starts with its prefix:

```cpp
TinyJVM::MavenClassSource maven("http://192.168.1.10:8080/maven2", "/sd/cache", &sdFileSystem);
maven.add("org.apache.commons:commons-codec:1.17.1", "org/apache/commons/codec/");
vm.addClassSource(&maven);
```

- The repository is an `http://` URL (the jar is downloaded into the cache directory, once) or a
  directory of the installed file system in the Maven layout (for example a local `~/.m2/repository`,
  used in place).
- `https://` needs TLS, which the device build does not have: use a mirror on the local network over
  `http://`, or a directory.
- Dependencies are not resolved: register every artifact the program needs, with its prefix.
- The downloads go through a `.part` file that is renamed when complete, so an interrupted download
  is not used.
- The host test runner takes the same options: `--maven REPO --maven-cache DIR --maven-artifact
  COORDINATES=PREFIX`. The `java.CodecTest.maven` test loads commons-codec from a Maven-layout
  directory this way.
