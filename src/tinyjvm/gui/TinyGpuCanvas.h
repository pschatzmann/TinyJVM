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
#include <vector>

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

  void line(int32_t x0, int32_t y0, int32_t x1, int32_t y1, uint32_t rgb) override {
    if (inside(x0, y0) && inside(x1, y1)) surface_->drawLine(x0, y0, x1, y1, color(rgb));
  }
  void circle(int32_t cx, int32_t cy, int32_t r, uint32_t rgb) override {
    if (r > 0 && cx - r >= 0 && cy - r >= 0) surface_->drawCircle(cx, cy, r, color(rgb));
  }
  void fillCircle(int32_t cx, int32_t cy, int32_t r, uint32_t rgb) override {
    if (r > 0 && cx - r >= 0 && cy - r >= 0) surface_->fillCircle(cx, cy, r, color(rgb));
  }
  void arc(int32_t cx, int32_t cy, int32_t r, int32_t startDeg, int32_t endDeg, int32_t thickness,
           uint32_t rgb) override {
    if (r > 0 && cx >= 0 && cy >= 0) {
      surface_->drawArc(cx, cy, r, static_cast<float>(startDeg), static_cast<float>(endDeg), color(rgb),
                        static_cast<uint8_t>(thickness > 0 ? thickness : 1));
    }
  }

  bool screenshot(const char* path, int32_t x, int32_t y, int32_t w, int32_t h) override {
    TinyJVM::FileSystem* fs = TinyJVM::fileSystem();
    if (!fs || !surface_) return false;
    // the part of the rectangle that is on the screen
    if (x < 0) { w += x; x = 0; }
    if (y < 0) { h += y; y = 0; }
    if (x + w > width_) w = width_ - x;
    if (y + h > height_) h = height_ - y;
    if (w <= 0 || h <= 0) return false;
    int file = fs->open(path, TinyJVM::FileSystem::ModeWrite);
    if (file < 0) return false;
    const uint32_t rowBytes = (static_cast<uint32_t>(w) * 3 + 3) & ~3u;
    const uint32_t imageBytes = rowBytes * static_cast<uint32_t>(h);
    uint8_t header[54] = {'B', 'M'};
    auto put32 = [&header](int at, uint32_t v) {
      for (int i = 0; i < 4; i++) header[at + i] = static_cast<uint8_t>(v >> (8 * i));
    };
    put32(2, 54 + imageBytes);  // file size
    put32(10, 54);              // offset of the pixels
    put32(14, 40);              // BITMAPINFOHEADER
    put32(18, static_cast<uint32_t>(w));
    put32(22, static_cast<uint32_t>(h));
    header[26] = 1;   // planes
    header[28] = 24;  // bits per pixel
    put32(34, imageBytes);
    bool ok = fs->write(file, header, sizeof(header));
    std::vector<uint8_t> row(rowBytes, 0);
    for (int32_t r = h - 1; ok && r >= 0; r--) {  // bottom-up rows, BGR
      for (int32_t c = 0; c < w; c++) {
        RGB p = surface_->getPixel(x + c, y + r);
        row[c * 3] = p.getBlue();
        row[c * 3 + 1] = p.getGreen();
        row[c * 3 + 2] = p.getRed();
      }
      ok = fs->write(file, row.data(), rowBytes);
    }
    fs->close(file);
    return ok;
  }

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
  bool inside(int32_t px, int32_t py) const { return px >= 0 && py >= 0 && px < width_ && py < height_; }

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
