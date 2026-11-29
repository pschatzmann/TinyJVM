// The interface of the device the Java GUI draws on. The C++ side is this interface and its
// implementations; the Java side (lib/java/tinyjvm/gui) calls it through the natives of UiDemo.ino.
// Colours are 0xRRGGBB; fonts are 0 (body), 1 (title), 2 (headline).
#pragma once

#include <cstdint>

/**
 * The device layer of the desktop GUI: drawing, text, clipping, presenting a frame and the input events. The widgets are Java; a device implements this interface.
 */
class CanvasDevice {
 public:
  virtual ~CanvasDevice() {}

  // Opens the display and the frame buffer. Returns false if that fails.
  virtual bool open() = 0;
  // Reads the window events (if any). Returns false once the window is closed.
  virtual bool pump() = 0;
  // The next raw input event (type << 24 | code), or -1 when none is waiting.
  virtual int32_t nextEvent() = 0;

  virtual int32_t width() const = 0;
  virtual int32_t height() const = 0;

  virtual void fillRect(int32_t x, int32_t y, int32_t w, int32_t h, uint32_t rgb) = 0;
  virtual void fillRoundRect(int32_t x, int32_t y, int32_t w, int32_t h, int32_t radius, uint32_t rgb) = 0;
  virtual void text(int32_t font, const char* text, int32_t x, int32_t y, uint32_t rgb) = 0;
  virtual int32_t textWidth(int32_t font, const char* text) = 0;
  virtual int32_t textHeight(int32_t font) = 0;
  virtual void clip(int32_t x, int32_t y, int32_t w, int32_t h) = 0;
  virtual void unclip() = 0;

  // Sends the frame to the display.
  virtual void present() = 0;

  // Whether the screen is touched; the point is valid when it is.
  virtual bool touched() = 0;
  virtual int32_t touchX() const = 0;
  virtual int32_t touchY() const = 0;
};
