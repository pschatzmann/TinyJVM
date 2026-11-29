# The tinyjvm.gui desktop demo (an SDL window): the widgets and the frame loop are Java (lib/java/tinyjvm/gui,
# the demos next to UiDemo.ino); UiDemo.ino is the device layer, the same sketch that runs on the ESP32-S3.
# The sketch itself is the desktop program, on the Arduino-Emulator: it supplies main() (setup(), then loop()) and
# Serial; ARDUINO makes TinyJVM use the Arduino API. Built when TJVM_UI_DESKTOP is ON (it needs TinyGPU, SDL2,
# TinyFonts, the Arduino-Emulator and a JDK).
# As on the device, the classes are embedded: JavaClasses.h is generated from the demos and the classes they reach.
find_program(TJVM_UI_JAVAC javac REQUIRED)
find_program(TJVM_UI_JAVA java REQUIRED)

set(UI_GEN ${CMAKE_CURRENT_BINARY_DIR})
file(GLOB UI_DEMO_SOURCES CONFIGURE_DEPENDS ${CMAKE_CURRENT_SOURCE_DIR}/*.java)
file(GLOB_RECURSE UI_LIB_SOURCES CONFIGURE_DEPENDS ${CMAKE_SOURCE_DIR}/lib/java/*.java)
# Every demo source is an entry class of the closure.
set(UI_ENTRIES)
foreach(src ${UI_DEMO_SOURCES})
  get_filename_component(name ${src} NAME_WE)
  list(APPEND UI_ENTRIES --entry ${name})
endforeach()

add_custom_command(
  OUTPUT ${UI_GEN}/JavaClasses.h
  COMMAND ${CMAKE_COMMAND} -E rm -rf ${UI_GEN}/tools ${UI_GEN}/lib ${UI_GEN}/demos
  COMMAND ${CMAKE_COMMAND} -E make_directory ${UI_GEN}/tools ${UI_GEN}/lib ${UI_GEN}/demos
  COMMAND ${TJVM_UI_JAVAC} --release 11 -nowarn -d ${UI_GEN}/tools ${CMAKE_SOURCE_DIR}/tools/Tools.java
  COMMAND ${TJVM_UI_JAVAC} -encoding UTF-8 --release 8 -nowarn -g:none -d ${UI_GEN}/lib ${UI_LIB_SOURCES}
  COMMAND ${TJVM_UI_JAVAC} -encoding UTF-8 --release 8 -nowarn -g:none -cp ${UI_GEN}/lib -d ${UI_GEN}/demos
          ${UI_DEMO_SOURCES}
  COMMAND ${TJVM_UI_JAVA} -cp ${UI_GEN}/tools Tools embed-app --classpath ${UI_GEN}/demos --classpath ${UI_GEN}/lib
          ${UI_ENTRIES} --entry java/lang/CaseInsensitiveOrder --namespace "" -o ${UI_GEN}/JavaClasses.h
  DEPENDS ${UI_DEMO_SOURCES} ${UI_LIB_SOURCES} ${CMAKE_SOURCE_DIR}/tools/Tools.java
  COMMENT "Embedding the UiDemo classes"
  VERBATIM)

# CMake does not compile a .ino as C++, so the sketch is copied to a .cpp in the build directory.
add_custom_command(
  OUTPUT ${UI_GEN}/UiDemo.cpp
  COMMAND ${CMAKE_COMMAND} -E copy ${CMAKE_CURRENT_SOURCE_DIR}/UiDemo.ino ${UI_GEN}/UiDemo.cpp
  DEPENDS ${CMAKE_CURRENT_SOURCE_DIR}/UiDemo.ino)
add_executable(tjvm_ui ${UI_GEN}/UiDemo.cpp ${UI_GEN}/JavaClasses.h)
target_compile_definitions(tjvm_ui PRIVATE ARDUINO=10813)
target_include_directories(tjvm_ui PRIVATE ${UI_GEN} ${CMAKE_SOURCE_DIR}/src ${TJVM_TINYFONTS_DIR}/src)
target_compile_definitions(tjvm_ui PRIVATE TINYGPU_AUTO_NAMESPACE)
target_link_libraries(tjvm_ui PRIVATE TinyGPU arduino_emulator)
set_target_properties(tjvm_ui PROPERTIES CXX_STANDARD 17 CXX_STANDARD_REQUIRED ON)
