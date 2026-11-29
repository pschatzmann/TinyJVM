// The desktop canvas: a TinyGPU canvas on the SDL window, with the window's events (closing the window, typed
// characters and key presses) for the event queue. The events are raw: type 1 a character, type 2 a key.
#pragma once

#include <SDL.h>

#include "TinyGpuCanvas.h"

/**
 * CanvasDevice on an SDL window (the desktop build).
 */
class SdlCanvas : public TinyGpuCanvas {
 public:
  SdlCanvas(tinygpu::LCDBoard& board, int32_t w, int32_t h) : TinyGpuCanvas(board, w, h) {}
  // A canvas of the size of the board's window.
  explicit SdlCanvas(tinygpu::LCDBoard& board) : TinyGpuCanvas(board) {}

 protected:
  void pollEvents() override {
    SDL_PumpEvents();
    SDL_Event quit;  // peeked, not taken: the touch driver still reads the other events
    if (SDL_PeepEvents(&quit, 1, SDL_PEEKEVENT, SDL_QUIT, SDL_QUIT) > 0) close();
    SDL_Event typed[32];
    int n = SDL_PeepEvents(typed, 32, SDL_GETEVENT, SDL_KEYDOWN, SDL_TEXTINPUT);
    for (int i = 0; i < n; i++) {
      if (typed[i].type == SDL_TEXTINPUT) {
        for (const char* c = typed[i].text.text; *c; c++) {
          push((1 << 24) | static_cast<unsigned char>(*c));
        }
      } else {
        push((2 << 24) | typed[i].key.keysym.sym);
      }
    }
  }
};
