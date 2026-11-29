cmake_minimum_required(VERSION 3.16)
project(TinyJVM VERSION 0.1.0 LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 11)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

# Header-only library target: consumers link it and include <TinyJVM.h>.
add_library(TinyJVM INTERFACE)
target_include_directories(TinyJVM INTERFACE
  $<BUILD_INTERFACE:${CMAKE_CURRENT_SOURCE_DIR}/src>
  $<INSTALL_INTERFACE:include/TinyJVM>)
target_compile_features(TinyJVM INTERFACE cxx_std_11)

option(TINYJVM_BUILD_TESTS "Build the host test suite" ON)
if(TINYJVM_BUILD_TESTS AND CMAKE_SOURCE_DIR STREQUAL PROJECT_SOURCE_DIR)
  enable_testing()
  add_subdirectory(test)
endif()

# Desktop GUI demo (examples/UiDemo): the Java widgets (lib/java/tinyjvm/gui) on a C++ device layer in an
# SDL2 window. The sketch runs on the Arduino-Emulator (Serial, setup() and loop() on the host). Needs local
# checkouts of TinyGPU and TinyFonts (or network access to fetch TinyGPU and the emulator).
option(TJVM_UI_DESKTOP "Build the desktop GUI demo (tjvm_ui)" OFF)
set(TJVM_TGPU_DIR "" CACHE PATH "TinyGPU checkout, for TJVM_UI_DESKTOP")
set(TJVM_TINYFONTS_DIR "" CACHE PATH "TinyFonts checkout, for TJVM_UI_DESKTOP")
set(TJVM_EMULATOR_DIR "" CACHE PATH "Arduino-Emulator checkout, for TJVM_UI_DESKTOP")
if(TJVM_UI_DESKTOP AND CMAKE_SOURCE_DIR STREQUAL PROJECT_SOURCE_DIR)
  # TinyGPU builds its own examples unless told not to.
  set(TGPU_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
  if(TJVM_TGPU_DIR)
    set(FETCHCONTENT_SOURCE_DIR_TINYGPU ${TJVM_TGPU_DIR} CACHE PATH "" FORCE)
  endif()
  if(TJVM_EMULATOR_DIR)
    set(FETCHCONTENT_SOURCE_DIR_ARDUINO_EMULATOR ${TJVM_EMULATOR_DIR} CACHE PATH "" FORCE)
  endif()
  include(FetchContent)
  FetchContent_Declare(
    tinygpu
    GIT_REPOSITORY https://github.com/pschatzmann/TinyGPU.git
    GIT_TAG        main
  )
  FetchContent_Declare(
    arduino_emulator
    GIT_REPOSITORY https://github.com/pschatzmann/Arduino-Emulator.git
    GIT_TAG        main
  )
  FetchContent_MakeAvailable(tinygpu arduino_emulator)
  add_subdirectory(examples/UiDemo)
endif()

install(DIRECTORY src/ DESTINATION include/TinyJVM FILES_MATCHING PATTERN "*.h")
install(TARGETS TinyJVM EXPORT TinyJVMTargets)
install(EXPORT TinyJVMTargets NAMESPACE TinyJVM:: DESTINATION lib/cmake/TinyJVM)
