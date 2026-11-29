// CanvasDevice on a TinyGPU board (the ESP32-S3 display, or the SDL window of the desktop board): the drawing
// through TinyGPU's surface and display, the text through TinyFonts, and the touch of the board.
#pragma once

#include <TinyGPU.h>
#include <TinyGPU/Boards/LCDBoards.h>
#include <TinyFonts/Integrations/TinyGPU.h>
#include <TinyFonts/Fonts/Lato12.h>
#include <TinyFonts/Fonts/Lato16.h>
#include <TinyFonts/Fonts/Lato32.h>

#include <cstring>
#include <deque>

#include "CanvasDevice.h"

/**
 * CanvasDevice on a TinyGPU display (the ESP32-S3 device).
 */
class TinyGpuCanvas : public CanvasDevice {
 public:
  using RGB = tinygpu::RGB565;

  TinyGpuCanvas(tinygpu::LCDBoard& board, int32_t w, int32_t h)
      : board_(board),
        width_(w),
        height_(h),
        fonts_{tinyfonts::TinyGPUFont<RGB>(tinyfonts::Lato12), tinyfonts::TinyGPUFont<RGB>(tinyfonts::Lato16),
               tinyfonts::TinyGPUFont<RGB>(tinyfonts::Lato32)} {}

  // A canvas of the size of the board's display.
  explicit TinyGpuCanvas(tinygpu::LCDBoard& board)
      : TinyGpuCanvas(board, static_cast<int32_t>(board.width()), static_cast<int32_t>(board.height())) {}

  ~TinyGpuCanvas() override {
    delete display_;
    delete surface_;
  }

  bool open() override {
    display_ = new tinygpu::DeviceOutput<RGB>(board_.display());
    surface_ = new tinygpu::Surface<RGB>(width_, height_, tinygpu::FontRGB565);
    return board_.begin() && display_->begin() && surface_->begin();
  }

  bool pump() override {
    pollEvents();
    return !closed_;
  }

  int32_t nextEvent() override {
    if (events_.empty()) return -1;
    int32_t e = events_.front();
    events_.pop_front();
    return e;
  }

  int32_t width() const override { return width_; }
  int32_t height() const override { return height_; }

  void fillRect(int32_t x, int32_t y, int32_t w, int32_t h, uint32_t rgb) override {
    surface_->fillRect(x, y, w, h, color(rgb));
  }

  void fillRoundRect(int32_t x, int32_t y, int32_t w, int32_t h, int32_t radius, uint32_t rgb) override {
    surface_->fillRoundRect(x, y, w, h, radius, color(rgb));
  }

  void text(int32_t font, const char* s, int32_t x, int32_t y, uint32_t rgb) override {
    RGB c = color(rgb);
    fonts_[font].drawText(*surface_, static_cast<int16_t>(x), static_cast<int16_t>(y), s, c, c, false);
  }

  int32_t textWidth(int32_t font, const char* s) override {
    return static_cast<int32_t>(fonts_[font].measureTextWidth(s));
  }

  int32_t textHeight(int32_t font) override { return static_cast<int32_t>(fonts_[font].getHeight(1)); }

  void clip(int32_t x, int32_t y, int32_t w, int32_t h) override { surface_->pushClipRect(x, y, w, h); }
  void unclip() override { surface_->popClipRect(); }

  void present() override { display_->writeData(*surface_); }

  bool touched() override {
    tinygpu::Point p;
    bool t = board_.touch() && board_.touch()->isTouched() && board_.touch()->getPoint(p);
    point_ = p;
    return t;
  }
  int32_t touchX() const override { return static_cast<int32_t>(point_.x); }
  int32_t touchY() const override { return static_cast<int32_t>(point_.y); }

 protected:
  // The window events of a subclass (the desktop's SDL window) go here; they fill the event queue and set
  // closed_. The board has none.
  virtual void pollEvents() {}

  void push(int32_t event) { events_.push_back(event); }
  void close() { closed_ = true; }

 private:
  RGB color(uint32_t rgb) const {
    return RGB::fromRGB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
  }

  tinygpu::LCDBoard& board_;
  int32_t width_;
  int32_t height_;
  tinyfonts::TinyGPUFont<RGB> fonts_[3];
  tinygpu::DeviceOutput<RGB>* display_ = nullptr;
  tinygpu::Surface<RGB>* surface_ = nullptr;
  tinygpu::Point point_;
  std::deque<int32_t> events_;
  bool closed_ = false;
};
