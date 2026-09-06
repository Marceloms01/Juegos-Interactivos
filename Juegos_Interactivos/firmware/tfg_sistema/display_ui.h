#pragma once

#include <SPI.h>
#include <TFT_eSPI.h>
#include "config_pins.h"

#if USE_TOUCH
#include <XPT2046_Touchscreen.h>
#endif

class DisplayUI {
 public:
  TFT_eSPI tft = TFT_eSPI();
#if USE_TOUCH
  XPT2046_Touchscreen touch = XPT2046_Touchscreen(TOUCH_CS_PIN);
#endif

  void begin() {
    pinMode(TFT_CS_PIN, OUTPUT);
    digitalWrite(TFT_CS_PIN, HIGH);
    pinMode(RFID_SS_PIN, OUTPUT);
    digitalWrite(RFID_SS_PIN, HIGH);
#if USE_TOUCH
    pinMode(TOUCH_CS_PIN, OUTPUT);
    digitalWrite(TOUCH_CS_PIN, HIGH);
#endif

    tft.init();
    tft.setRotation(1);
    // Tu panel muestra colores invertidos (azul→amarillo, verde→morado).
    // invertDisplay(true) los corrige.
    tft.invertDisplay(true);
    tft.fillScreen(TFT_BLACK);
    Serial.println("[TFT] Listo (inversion ON). Menu: Simon=rojo, Tarjetas=azul.");
#if USE_TOUCH
    touch.begin();
    touch.setRotation(1);
#endif
  }

  // Llamar antes de dibujar si se ha usado el RFID
  void claimSpi() {
    digitalWrite(RFID_SS_PIN, HIGH);
    digitalWrite(TFT_CS_PIN, HIGH);
  }

  void showFeedback(bool correct, const char *message) {
    claimSpi();
    const uint16_t color = correct ? TFT_GREEN : TFT_RED;
    Serial.printf("[TFT] Feedback %s\n", correct ? "VERDE (acierto)" : "ROJO (fallo)");
    tft.fillScreen(color);
    tft.setTextColor(TFT_WHITE, color);
    tft.setTextDatum(MC_DATUM);
    tft.drawString(correct ? "CORRECTO" : "INCORRECTO", 240, 120, 4);
    if (message != nullptr) {
      tft.drawString(message, 240, 180, 2);
    }
    delay(correct ? 800 : 1000);
    tft.fillScreen(TFT_BLACK);
  }

  void showButtonPress(const char *colorName) {
    claimSpi();
    tft.fillScreen(TFT_DARKGREY);
    tft.setTextColor(TFT_WHITE, TFT_DARKGREY);
    tft.setTextDatum(MC_DATUM);
    tft.drawString("Pulsado", 240, 100, 2);
    tft.drawString(colorName != nullptr ? colorName : "?", 240, 160, 4);
    delay(450);
  }

  void drawIdleScreen() {
    claimSpi();
    tft.fillScreen(TFT_WHITE);
    tft.setTextColor(TFT_BLACK, TFT_WHITE);
    tft.setTextDatum(MC_DATUM);
#if TFG_MODO_PRUEBA
    tft.drawString("TFG — Prueba", 240, 40, 4);
    tft.drawString("Simon + pantalla", 240, 85, 2);
    tft.setTextColor(TFT_WHITE, TFT_DARKGREEN);
    tft.fillRoundRect(40, 140, 400, 70, 12, TFT_DARKGREEN);
    tft.drawString("Pulsa INICIO (GPIO 14)", 240, 175, 2);
#else
    tft.drawString("Sistema TFG", 240, 40, 4);
    tft.setTextColor(TFT_DARKGREY, TFT_WHITE);
    tft.drawString("Pulsa un boton para empezar", 240, 85, 2);

    // Simón = rojo | Tarjetas = azul
    tft.fillRoundRect(40, 120, 400, 60, 12, TFT_RED);
    tft.setTextColor(TFT_WHITE, TFT_RED);
    tft.drawString("Simon Dice  (GPIO 14)", 240, 150, 2);

    tft.fillRoundRect(40, 200, 400, 60, 12, TFT_BLUE);
    tft.setTextColor(TFT_WHITE, TFT_BLUE);
    tft.drawString("Tarjetas  (GPIO 13)", 240, 230, 2);
#endif
  }

  void drawMenu() { drawIdleScreen(); }

  void drawSimonScreen(int level) {
    claimSpi();
    tft.fillScreen(TFT_BLACK);
    tft.setTextColor(TFT_WHITE, TFT_BLACK);
    tft.setTextDatum(TC_DATUM);
    tft.drawString("SIMON DICE", 240, 20, 4);
    char buf[32];
    snprintf(buf, sizeof(buf), "Nivel: %d", level);
    tft.drawString(buf, 240, 80, 2);
    tft.setTextColor(TFT_LIGHTGREY, TFT_BLACK);
    tft.drawString("Verde = acierto  |  Rojo = fallo", 240, 265, 2);
    tft.drawString("GPIO14 otra vez = menu", 240, 290, 1);
  }

  // Registro de tarjetas en pantalla (sin monitor serie)
  void drawRfidRegisterScreen(int step, int total, const char *animalName) {
    claimSpi();
    tft.fillScreen(TFT_BLACK);
    tft.setTextColor(TFT_ORANGE, TFT_BLACK);
    tft.setTextDatum(TC_DATUM);
    tft.drawString("REGISTRO DE TARJETAS", 240, 20, 4);
    char buf[40];
    snprintf(buf, sizeof(buf), "Paso %d / %d", step, total);
    tft.setTextColor(TFT_WHITE, TFT_BLACK);
    tft.drawString(buf, 240, 80, 2);
    tft.drawString("Acerca la tarjeta de:", 240, 130, 2);
    tft.setTextColor(TFT_CYAN, TFT_BLACK);
    tft.drawString(animalName != nullptr ? animalName : "?", 240, 180, 4);
    tft.setTextColor(TFT_LIGHTGREY, TFT_BLACK);
    tft.drawString("Una tarjeta distinta por animal", 240, 260, 1);
  }

  // Nivel de juego Tarjetas (como Simón)
  void drawRfidLevelScreen(int level, int totalLevels, const char *animalName,
                           const char *status, int hits, int fails) {
    claimSpi();
    tft.fillScreen(TFT_BLACK);
    tft.setTextColor(TFT_WHITE, TFT_BLACK);
    tft.setTextDatum(TC_DATUM);
    tft.drawString("TARJETAS", 240, 15, 4);

    char buf[48];
    snprintf(buf, sizeof(buf), "Nivel %d / %d", level, totalLevels);
    tft.drawString(buf, 240, 60, 2);

    tft.setTextColor(TFT_YELLOW, TFT_BLACK);
    tft.drawString("Sonido:", 240, 100, 2);
    tft.setTextColor(TFT_CYAN, TFT_BLACK);
    tft.drawString(animalName != nullptr ? animalName : "?", 240, 140, 4);

    tft.setTextColor(TFT_WHITE, TFT_BLACK);
    tft.drawString(status != nullptr ? status : "", 240, 195, 2);

    snprintf(buf, sizeof(buf), "Aciertos: %d   Fallos: %d", hits, fails);
    tft.drawString(buf, 240, 240, 2);

    tft.setTextColor(TFT_LIGHTGREY, TFT_BLACK);
    tft.drawString("GPIO13 otra vez = menu", 240, 290, 1);
  }

  // Compatibilidad
  void drawRfidListenScreen(int hits, int tries) {
    drawRfidLevelScreen(hits + 1, 5, "?", "Escucha y pasa la tarjeta", hits, tries - hits);
  }

  void drawRfidScreen(const char *targetAnimal, int hits, int tries) {
    drawRfidLevelScreen(hits + 1, 5, targetAnimal, "Pasa la tarjeta", hits, tries - hits);
  }

  int pollMenuTouch() {
#if USE_TOUCH
    if (!touch.touched()) return 0;
    TS_Point p = touch.getPoint();
    int x = map(p.x, 300, 3800, 0, 480);
    int y = map(p.y, 300, 3800, 0, 320);
    delay(80);
    while (touch.touched()) { delay(10); }
    if (x >= 40 && x <= 440 && y >= 90 && y <= 160) return 1;
    if (x >= 40 && x <= 440 && y >= 180 && y <= 250) return 2;
#endif
    return 0;
  }

  bool pollReplaySound() { return false; }
  bool pollBackToMenu() { return false; }
};
