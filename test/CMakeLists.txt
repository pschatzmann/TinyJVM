# Host test suite.
#
# Every test/java/<Name>.java with a public static main() becomes a CTest test
# automatically. Three variants run per class:
#   java.<Name>           default configuration
#   java.<Name>.gc        heap limited to 64 KB, so the collector runs constantly
#   java.<Name>.psram     objects allocated in an external PSRAM-style region
# A matching <Name>.expected file, when present, is compared with the output.
# Expected outputs were produced by the reference JVM (javac/java 8 target).

add_executable(tjvm_runner host/Runner.cpp)
target_link_libraries(tjvm_runner PRIVATE TinyJVM)
target_compile_definitions(tjvm_runner PRIVATE TJVM_WITH_TZDB TJVM_WITH_TLS TJVM_AUDIO_NULL_DEFAULT TJVM_FS_POSIX)

add_executable(tjvm_unit host/UnitTests.cpp)
target_link_libraries(tjvm_unit PRIVATE TinyJVM)
# The parser tests read the compiled library classes (see the classes target below).
target_compile_definitions(tjvm_unit PRIVATE TJVM_TEST_CLASSES="${CMAKE_CURRENT_BINARY_DIR}/classes")
add_dependencies(tjvm_unit tjvm_java_classes)

add_test(NAME unit COMMAND tjvm_unit)

# The Arduino network backend (-DTJVM_NET_ARDUINO), tested with mock WiFiClient/WiFiServer classes over POSIX sockets.
add_executable(tjvm_net_arduino host/NetArduinoTest.cpp)
target_link_libraries(tjvm_net_arduino PRIVATE TinyJVM)
target_compile_definitions(tjvm_net_arduino PRIVATE TJVM_NET_ARDUINO)
add_test(NAME net.arduino COMMAND tjvm_net_arduino)

find_program(TJVM_JAVAC javac)
find_program(TJVM_JAVA java)
# The build and embedding tools (tools/Tools.java) are compiled once, for the closure tests.
set(TJVM_TOOLS_DIR ${CMAKE_CURRENT_BINARY_DIR}/tools)
if(TJVM_JAVAC AND TJVM_JAVA)
  add_custom_command(
    OUTPUT ${TJVM_TOOLS_DIR}/Tools.class
    COMMAND ${CMAKE_COMMAND} -E make_directory ${TJVM_TOOLS_DIR}
    COMMAND ${TJVM_JAVAC} --release 11 -nowarn -d ${TJVM_TOOLS_DIR} ${CMAKE_SOURCE_DIR}/tools/Tools.java
    DEPENDS ${CMAKE_SOURCE_DIR}/tools/Tools.java
    COMMENT "Compiling tools/Tools.java")
  add_custom_target(tjvm_tools ALL DEPENDS ${TJVM_TOOLS_DIR}/Tools.class)
endif()
if(NOT TJVM_JAVAC)
  message(WARNING "javac not found: the Java-based tests are not registered")
  return()
endif()

file(GLOB TJVM_JAVA_SOURCES CONFIGURE_DEPENDS ${CMAKE_CURRENT_SOURCE_DIR}/java/*.java)
# The Java class library (java.util, java.lang wrappers) is compiled alongside
# the tests, so the tests run against the same classes that ship to devices.
file(GLOB_RECURSE TJVM_LIB_SOURCES CONFIGURE_DEPENDS ${CMAKE_SOURCE_DIR}/lib/java/*.java)
set(TJVM_ALL_JAVA ${TJVM_JAVA_SOURCES} ${TJVM_LIB_SOURCES})
set(TJVM_CLASS_DIR ${CMAKE_CURRENT_BINARY_DIR}/classes)
set(TJVM_STAMP ${CMAKE_CURRENT_BINARY_DIR}/classes.stamp)

add_custom_command(
  OUTPUT ${TJVM_STAMP}
  COMMAND ${CMAKE_COMMAND} -E make_directory ${TJVM_CLASS_DIR}
  COMMAND ${TJVM_JAVAC} -encoding UTF-8 --release 8 -nowarn -d ${TJVM_CLASS_DIR} ${TJVM_ALL_JAVA}
  COMMAND ${CMAKE_COMMAND} -E touch ${TJVM_STAMP}
  DEPENDS ${TJVM_ALL_JAVA}
  COMMENT "Compiling Java test classes (javac --release 8)")
add_custom_target(tjvm_java_classes ALL DEPENDS ${TJVM_STAMP})

# The same classes packaged with the jar tool: deflated (the default) and stored.
find_program(TJVM_JAR_TOOL jar)
set(TJVM_JAR_FILES OFF)
if(TJVM_JAR_TOOL)
  set(TJVM_JAR_DEFLATED ${CMAKE_CURRENT_BINARY_DIR}/tinyjvm-tests.jar)
  set(TJVM_JAR_STORED ${CMAKE_CURRENT_BINARY_DIR}/tinyjvm-tests-stored.jar)
  add_custom_command(
    OUTPUT ${TJVM_JAR_DEFLATED}
    COMMAND ${TJVM_JAR_TOOL} --create --file ${TJVM_JAR_DEFLATED} -C ${TJVM_CLASS_DIR} .
    DEPENDS ${TJVM_STAMP}
    COMMENT "Packaging test classes as a deflated JAR")
  add_custom_command(
    OUTPUT ${TJVM_JAR_STORED}
    COMMAND ${TJVM_JAR_TOOL} --create --no-compress --file ${TJVM_JAR_STORED} -C ${TJVM_CLASS_DIR} .
    DEPENDS ${TJVM_STAMP}
    COMMENT "Packaging test classes as a stored JAR")
  add_custom_target(tjvm_jars ALL DEPENDS ${TJVM_JAR_DEFLATED} ${TJVM_JAR_STORED})
  set(TJVM_JAR_FILES ON)
endif()

foreach(src ${TJVM_JAVA_SOURCES})
  get_filename_component(name ${src} NAME_WE)
  set(expect_args)
  if(EXISTS ${CMAKE_CURRENT_SOURCE_DIR}/java/${name}.expected)
    set(expect_args --expect ${CMAKE_CURRENT_SOURCE_DIR}/java/${name}.expected)
  endif()
  set(base COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR} --main ${name} ${expect_args})

  add_test(NAME java.${name} ${base})
  # Heap for the GC-stress variant. Loading the time-zone rules peaks at about 384 KB.
  set(gc_heap 65536)
  if(name STREQUAL "TimeApiTest" OR name STREQUAL "TextFormatTest" OR name STREQUAL "ArraySwapTest")
    set(gc_heap 393216)
    if(name STREQUAL "ArraySwapTest")
      set(gc_heap 1048576)
    endif()
  endif()
  add_test(NAME java.${name}.gc COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR}
           --main ${name} ${expect_args} --heap ${gc_heap})
  add_test(NAME java.${name}.psram COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR}
           --main ${name} ${expect_args} --psram)
  # The class closure of the program must be complete: only the classes it can
  # reach are copied into an empty directory, and the program must still pass.
  add_test(NAME java.${name}.closure COMMAND ${TJVM_JAVA} -cp ${TJVM_TOOLS_DIR} Tools check-closure
           --classpath ${TJVM_CLASS_DIR}
           --runner $<TARGET_FILE:tjvm_runner> --main ${name} ${expect_args}
           --keep org/apache/harmony/luni/internal/net/www/protocol/
           --keep java/util/StandardProperties --keep java/lang/CaseInsensitiveOrder
           --keep java/net/ConnectException --keep java/net/SocketTimeoutException
           --keep javax/net/ssl/SSLHandshakeException
           --keep java/lang/StringFormatter --keep java/util/regex/Pattern)
  # Code swapping: a 4 KB budget for the bytecode in RAM, so classes are written to files and
  # read back all the time. The output must not change.
  # Each variant has its own swap directory: variants run in parallel, and the code and array
  # swap files of one variant must not be overwritten by another.
  set(swap_dir ${CMAKE_CURRENT_BINARY_DIR}/swap/${name}-code)
  file(MAKE_DIRECTORY ${swap_dir})
  add_test(NAME java.${name}.swap COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR}
           --main ${name} ${expect_args} --code-budget 4096 --swap-dir ${swap_dir})
  file(MAKE_DIRECTORY ${CMAKE_CURRENT_BINARY_DIR}/swap/${name}-idle ${CMAKE_CURRENT_BINARY_DIR}/swap/${name}-arr)
  # Idle code swapping (only for IdleSwapTest): classes not called for 1000 calls are written out.
  if(name STREQUAL "IdleSwapTest")
    add_test(NAME java.${name}.idle COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR}
             --main ${name} ${expect_args} --code-idle 1000 --swap-dir ${CMAKE_CURRENT_BINARY_DIR}/swap/${name}-idle)
  endif()
  # Array swapping (only for ArraySwapTest): a small heap, with the array payloads in RAM
  # capped at 16 KB, so arrays are written to files while they are in use.
  if(name STREQUAL "ArraySwapTest")
    add_test(NAME java.${name}.arrswap COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR}
             --main ${name} ${expect_args} --heap 1048576 --array-budget 16384 --array-min 4096
             --swap-dir ${CMAKE_CURRENT_BINARY_DIR}/swap/${name}-arr)
  endif()
  if(TJVM_JAR_FILES)
    add_test(NAME java.${name}.jar COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR}
             --main ${name} ${expect_args} --jar ${TJVM_JAR_DEFLATED})
    add_test(NAME java.${name}.jar-stored COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR}
             --main ${name} ${expect_args} --jar ${TJVM_JAR_STORED})
  endif()
endforeach()


# ---- Jar tests: real open-source libraries running on TinyJVM -----------------
# test/jars/<Name>.java is compiled against the library jar it uses (javac on the
# host), then run by tjvm_runner with that jar loaded. The jars come from Maven
# Central and are verified by SHA-1; they are cached in the build directory. When
# a jar cannot be fetched (no network), its tests are skipped with a warning.
set(TJVM_JAR_DIR ${CMAKE_CURRENT_BINARY_DIR}/jars)
set(TJVM_MAVEN https://repo1.maven.org/maven2)
set(TJVM_JAR_TESTS ON)

# name | Maven path | SHA-1 of the jar
set(TJVM_LIBRARY_JARS
  "commons-codec-1.17.1.jar|commons-codec/commons-codec/1.17.1|973638b7149d333563584137ebf13a691bb60579"
  "commons-lang3-3.17.0.jar|org/apache/commons/commons-lang3/3.17.0|b17d2136f0460dcc0d2016ceefca8723bdf4ee70"
  "jsoup-1.18.1.jar|org/jsoup/jsoup/1.18.1|cb7cd991d47b44101cbe4655dec611cdc01f8a02"
  "jackson-core-2.17.2.jar|com/fasterxml/jackson/core/jackson-core/2.17.2|969a35cb35c86512acbadcdbbbfb044c877db814"
  "jackson-databind-2.17.2.jar|com/fasterxml/jackson/core/jackson-databind/2.17.2|e6deb029e5901e027c129341fac39e515066b68c"
  "jackson-annotations-2.17.2.jar|com/fasterxml/jackson/core/jackson-annotations/2.17.2|147b7b9412ffff24339f8aba080b292448e08698"
  "junit-4.13.2.jar|junit/junit/4.13.2|8ac9e16d933b6fb43bc7f576336b8f4d7eb5ba12"
  "hamcrest-core-1.3.jar|org/hamcrest/hamcrest-core/1.3|42a25dc3219429f0e5d060061f71acb49bf010a0"
  "slf4j-api-2.0.16.jar|org/slf4j/slf4j-api/2.0.16|0172931663a09a1fa515567af5fbef00897d3c04"
  "logback-core-1.5.12.jar|ch/qos/logback/logback-core/1.5.12|65b1fa25fe8d8e4bdc140e79eb67ac6741f775e2"
  "logback-classic-1.5.12.jar|ch/qos/logback/logback-classic/1.5.12|3790d1a62e868f7915776dfb392bd9a29ce8d954"
  "nanohttpd-2.3.1.jar|org/nanohttpd/nanohttpd/2.3.1|a8d54d1ca554a77f377eff6bf9e16ca8383c8f6c"
  "gson-2.11.0.jar|com/google/code/gson/gson/2.11.0|527175ca6d81050b53bdd4c457a6d6e017626b0e"
  "commons-io-2.16.1.jar|commons-io/commons-io/2.16.1|377d592e740dc77124e0901291dbfaa6810a200e"
  "commons-csv-1.11.0.jar|org/apache/commons/commons-csv/1.11.0|8f2dc805097da534612128b7cdf491a5a76752bf"
  "guava-33.3.1-jre.jar|com/google/guava/guava/33.3.1-jre|852f8b363da0111e819460021ca693cacca3e8db"
  "failureaccess-1.0.2.jar|com/google/guava/failureaccess/1.0.2|c4a06a64e650562f30b7bf9aaec1bfed43aca12b"
  "log4j-api-2.23.1.jar|org/apache/logging/log4j/log4j-api/2.23.1|9c15c29c526d9c6783049c0a77722693c66706e1"
  "log4j-core-2.23.1.jar|org/apache/logging/log4j/log4j-core/2.23.1|905802940e2c78042d75b837c136ac477d2b4e4d"
  "jcodec-0.2.5.jar|org/jcodec/jcodec/0.2.5|0b1968a3dbf46aa5ac9630ce9e3cbf67c4940d08"
  "httpclient-4.5.14.jar|org/apache/httpcomponents/httpclient/4.5.14|1194890e6f56ec29177673f2f12d0b8e627dec98"
  "httpcore-4.4.16.jar|org/apache/httpcomponents/httpcore/4.4.16|51cf043c87253c9f58b539c9f7e44c8894223850"
  "commons-logging-1.2.jar|commons-logging/commons-logging/1.2|4bfc12adfe4842bf07b657f0369c4cb522955686"
  "javax.servlet-api-4.0.1.jar|javax/servlet/javax.servlet-api/4.0.1|a27082684a2ff0bf397666c3943496c44541d1ca")

# PgTest needs a PostgreSQL server on 127.0.0.1:55432 (for example the docker container described in
# the wiki page Tests: https://github.com/pschatzmann/TinyJVM/wiki/Tests). It is off by default, so the default build does not need a server or the driver jar.
option(TJVM_POSTGRES_TESTS "Run PgTest against a PostgreSQL server on 127.0.0.1:55432" OFF)
if(TJVM_POSTGRES_TESTS)
  list(APPEND TJVM_LIBRARY_JARS
    "postgresql-42.7.4.jar|org/postgresql/postgresql/42.7.4|264310fd7b2cd76738787dc0b9f7ea2e3b11adc1")
endif()


set(TJVM_LIBRARY_JAR_FILES)
foreach(entry ${TJVM_LIBRARY_JARS})
  string(REPLACE "|" ";" fields "${entry}")
  list(GET fields 0 jar_name)
  list(GET fields 1 jar_path)
  list(GET fields 2 jar_sha1)
  set(jar_file ${TJVM_JAR_DIR}/${jar_name})
  file(DOWNLOAD ${TJVM_MAVEN}/${jar_path}/${jar_name} ${jar_file}
       STATUS download_status EXPECTED_HASH SHA1=${jar_sha1} TIMEOUT 120 TLS_VERIFY ON)
  list(GET download_status 0 download_code)
  if(NOT download_code EQUAL 0)
    message(WARNING "Jar tests disabled: cannot fetch ${jar_name} (${download_status})")
    set(TJVM_JAR_TESTS OFF)
  endif()
  list(APPEND TJVM_LIBRARY_JAR_FILES ${jar_file})
endforeach()

# Jar test programs: main class (package path allowed), and the library jar it needs.
# The expected output is test/jars/<main class>.expected.
set(TJVM_JAR_TEST_PROGRAMS
  "CodecTest|commons-codec-1.17.1.jar"
  "CodecFullTest|commons-codec-1.17.1.jar"
  "LangTest|commons-lang3-3.17.0.jar"
  "JsoupTest|jsoup-1.18.1.jar"
  "JacksonTest|jackson-core-2.17.2.jar"
  "JacksonDatabindTest|jackson-core-2.17.2.jar+jackson-databind-2.17.2.jar+jackson-annotations-2.17.2.jar"
  "JUnitBasicTest|junit-4.13.2.jar+hamcrest-core-1.3.jar"
  "JUnitFeaturesRun|junit-4.13.2.jar+hamcrest-core-1.3.jar"
  "LogbackTest|logback-classic-1.5.12.jar+logback-core-1.5.12.jar+slf4j-api-2.0.16.jar"
  "fi/iki/elonen/NanoTest|nanohttpd-2.3.1.jar"
  "fi/iki/elonen/NanoServerTest|nanohttpd-2.3.1.jar"
  "GsonTest|gson-2.11.0.jar"
  "GsonFullTest|gson-2.11.0.jar"
  "JcodecTest|jcodec-0.2.5.jar"
  "LangFullTest|commons-lang3-3.17.0.jar"
  "HttpClientTest|httpclient-4.5.14.jar+httpcore-4.4.16.jar+commons-logging-1.2.jar"
  "ServletTest|javax.servlet-api-4.0.1.jar"
  "IoTest|commons-io-2.16.1.jar"
  "CsvTest|commons-csv-1.11.0.jar+commons-io-2.16.1.jar+commons-codec-1.17.1.jar"
  "IoStreamTest|commons-io-2.16.1.jar"
  "CsvPrinterTest|commons-csv-1.11.0.jar+commons-io-2.16.1.jar+commons-codec-1.17.1.jar"
  "IoFilesTest|commons-io-2.16.1.jar"
  "GuavaCollectTest|guava-33.3.1-jre.jar+failureaccess-1.0.2.jar"
  "GuavaStringTest|guava-33.3.1-jre.jar+failureaccess-1.0.2.jar"
  "GuavaBaseTest|guava-33.3.1-jre.jar+failureaccess-1.0.2.jar"
  "GuavaHashTest|guava-33.3.1-jre.jar+failureaccess-1.0.2.jar"
  "GuavaCacheTest|guava-33.3.1-jre.jar+failureaccess-1.0.2.jar"
  "Log4jTest|log4j-api-2.23.1.jar"
  "ServiceResourceTest|log4j-api-2.23.1.jar"
  "Log4jCoreTest|log4j-api-2.23.1.jar+log4j-core-2.23.1.jar"
  "Log4jPropertiesTest|log4j-api-2.23.1.jar+log4j-core-2.23.1.jar")
if(TJVM_POSTGRES_TESTS)
  list(APPEND TJVM_JAR_TEST_PROGRAMS "PgTest|postgresql-42.7.4.jar")
endif()




if(TJVM_JAR_TESTS)
  file(GLOB_RECURSE TJVM_JAR_TEST_SOURCES CONFIGURE_DEPENDS ${CMAKE_CURRENT_SOURCE_DIR}/jars/*.java)
  # PgTest is compiled only with the PostgreSQL driver jar, which is fetched with TJVM_POSTGRES_TESTS.
  if(NOT TJVM_POSTGRES_TESTS)
    list(FILTER TJVM_JAR_TEST_SOURCES EXCLUDE REGEX "/PgTest\\.java$")
  endif()
  set(TJVM_JAR_TEST_STAMP ${CMAKE_CURRENT_BINARY_DIR}/jar-tests.stamp)
  list(JOIN TJVM_LIBRARY_JAR_FILES ":" TJVM_JAR_CLASSPATH)
  add_custom_command(
    OUTPUT ${TJVM_JAR_TEST_STAMP}
    COMMAND ${CMAKE_COMMAND} -E make_directory ${TJVM_CLASS_DIR}
    COMMAND ${TJVM_JAVAC} -encoding UTF-8 --release 8 -nowarn -cp "${TJVM_JAR_CLASSPATH}"
            -d ${TJVM_CLASS_DIR} ${TJVM_JAR_TEST_SOURCES}
    COMMAND ${CMAKE_COMMAND} -E touch ${TJVM_JAR_TEST_STAMP}
    DEPENDS ${TJVM_JAR_TEST_SOURCES} ${TJVM_LIBRARY_JAR_FILES}
    COMMENT "Compiling jar test programs against the library jars")
  add_custom_target(tjvm_jar_test_classes ALL DEPENDS ${TJVM_JAR_TEST_STAMP} tjvm_java_classes)

  foreach(entry ${TJVM_JAR_TEST_PROGRAMS})
    string(REPLACE "|" ";" fields "${entry}")
    list(GET fields 0 main)
    list(GET fields 1 jar_name)
    string(REPLACE "/" "." test_name "${main}")
    # A program may need several library jars: they are joined with '+'.
    string(REPLACE "+" ";" jar_names "${jar_name}")
    set(jar_args)
    foreach(one_jar ${jar_names})
      list(APPEND jar_args --jar ${TJVM_JAR_DIR}/${one_jar})
    endforeach()
    set(expect_args --expect ${CMAKE_CURRENT_SOURCE_DIR}/jars/${main}.expected)
    add_test(NAME jar.${test_name} COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR}
             --main ${main} ${expect_args} ${jar_args})
    add_test(NAME jar.${test_name}.psram COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR}
             --main ${main} ${expect_args} ${jar_args} --psram)
    # Programs that write directories in the working directory share its lock with the file I/O tests.
    if(main STREQUAL "IoFilesTest" OR main STREQUAL "Log4jPropertiesTest")
      set_tests_properties(jar.${test_name} jar.${test_name}.psram PROPERTIES RESOURCE_LOCK tjvm-fileio-cwd)
    endif()
  endforeach()
else()
  message(WARNING "Jar tests are not registered (see the warning above)")
endif()

# A JAR whose manifest names the Main-Class: the runner starts it with --jar-main,
# which goes through JarLoader::runMain (the way a packaged application starts).
if(TJVM_JAR_FILES)
  set(TJVM_MAIN_JAR ${CMAKE_CURRENT_BINARY_DIR}/tinyjvm-main.jar)
  add_custom_command(
    OUTPUT ${TJVM_MAIN_JAR}
    COMMAND ${TJVM_JAR_TOOL} --create --file ${TJVM_MAIN_JAR} --main-class HelloTest -C ${TJVM_CLASS_DIR} .
    DEPENDS ${TJVM_STAMP}
    COMMENT "Packaging an application JAR with Main-Class HelloTest")
  add_custom_target(tjvm_main_jar ALL DEPENDS ${TJVM_MAIN_JAR})
  add_test(NAME jar.main.HelloTest COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR}
           --jar ${TJVM_MAIN_JAR} --jar-main
           --expect ${CMAKE_CURRENT_SOURCE_DIR}/java/HelloTest.expected)
endif()

# FileIoTest writes a fixed directory in the working directory, so its variants must not run
# in parallel with each other.
get_property(TJVM_ALL_TESTS DIRECTORY PROPERTY TESTS)
set(TJVM_FILEIO_TESTS)
foreach(t ${TJVM_ALL_TESTS})
  if(t MATCHES "^java\\.(FileIoTest|NioFileTest)")
    list(APPEND TJVM_FILEIO_TESTS ${t})
  endif()
endforeach()
if(TJVM_FILEIO_TESTS)
  set_tests_properties(${TJVM_FILEIO_TESTS} PROPERTIES RESOURCE_LOCK tjvm-fileio-cwd)
endif()

# Maven source: CodecTest runs with its library loaded from a repository in the Maven layout
# (a directory of the file system, as a local ~/.m2/repository would be), not from --jar.
set(TJVM_MAVEN_REPO ${CMAKE_CURRENT_BINARY_DIR}/maven-repo)
set(TJVM_MAVEN_CODEC ${TJVM_JAR_DIR}/commons-codec-1.17.1.jar)
if(EXISTS ${TJVM_MAVEN_CODEC})
  file(COPY ${TJVM_MAVEN_CODEC} DESTINATION ${TJVM_MAVEN_REPO}/commons-codec/commons-codec/1.17.1)
  file(MAKE_DIRECTORY ${CMAKE_CURRENT_BINARY_DIR}/maven-cache)
  add_test(NAME java.CodecTest.maven COMMAND tjvm_runner --classes ${TJVM_CLASS_DIR}
           --main CodecTest --expect ${CMAKE_CURRENT_SOURCE_DIR}/jars/CodecTest.expected
           --maven ${TJVM_MAVEN_REPO} --maven-cache ${CMAKE_CURRENT_BINARY_DIR}/maven-cache
           --maven-artifact commons-codec:commons-codec:1.17.1=org/apache/commons/codec/)
endif()
