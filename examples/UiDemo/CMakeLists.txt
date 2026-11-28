# The tinyjvm.gui desktop demo (an SDL window): the widgets and the frame loop are Java (lib/java/tinyjvm/gui,
# the demos next to UiDemo.ino); UiDemo.ino is the device layer, the same sketch that runs on the ESP32-S3.
# The sketch itself is the desktop program: TJVM_DESKTOP makes TinyJVM.h supply main(). Built when TJVM_UI_DESKTOP
# is ON (it needs TinyGPU, SDL2 and TinyFonts).
# CMake does not compile a .ino as C++, so the sketch is copied to a .cpp in the build directory.
add_custom_command(
  OUTPUT ${CMAKE_CURRENT_BINARY_DIR}/UiDemo.cpp
  COMMAND ${CMAKE_COMMAND} -E copy ${CMAKE_CURRENT_SOURCE_DIR}/UiDemo.ino ${CMAKE_CURRENT_BINARY_DIR}/UiDemo.cpp
  DEPENDS ${CMAKE_CURRENT_SOURCE_DIR}/UiDemo.ino)
add_executable(tjvm_ui ${CMAKE_CURRENT_BINARY_DIR}/UiDemo.cpp)
target_compile_definitions(tjvm_ui PRIVATE TJVM_DESKTOP=1)
target_include_directories(tjvm_ui PRIVATE ${CMAKE_SOURCE_DIR}/src ${TJVM_TINYFONTS_DIR}/src)
target_compile_definitions(tjvm_ui PRIVATE TINYGPU_AUTO_NAMESPACE)
target_link_libraries(tjvm_ui PRIVATE TinyGPU)
set_target_properties(tjvm_ui PROPERTIES CXX_STANDARD 17 CXX_STANDARD_REQUIRED ON)
