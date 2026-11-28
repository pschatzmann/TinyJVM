// TinyJVM - a header-only Java bytecode interpreter for microcontrollers.
//
// Include this single header from your sketch:
//
//   #include <TinyJVM.h>
//
// Everything is implemented in headers under src/tinyjvm/, so the library
// needs no compilation step of its own.
#pragma once

#include "tinyjvm/ClassParser.h"
#include "tinyjvm/Config.h"
#include "tinyjvm/Heap.h"
#include "tinyjvm/Jar.h"
#include "tinyjvm/Psram.h"
#include "tinyjvm/Sources.h"
#include "tinyjvm/Types.h"
#include "tinyjvm/VM.h"
#include "tinyjvm/JarLoader.h"
#include "tinyjvm/Maven.h"
#include "tinyjvm/DesktopMain.h"  // main() of a desktop build (TJVM_DESKTOP)
