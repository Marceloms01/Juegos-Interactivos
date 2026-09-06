/*
 * Sistema TFG — Simón Dice + Tarjetas RFID + TFT (rojo/verde)
 *
 * MODO PRUEBA (config_pins.h → TFG_MODO_PRUEBA 1):
 *   Solo Simón + botones/LEDs normales + TFT verde/rojo
 *   Sin RFID ni DFPlayer
 *
 * Botones de inicio:
 *   GPIO 14 → Simón Dice
 *   GPIO 13 → Tarjetas (solo si USE_RFID 1)
 *
 * Librerías:
 *   - TFT_eSPI (Bodmer) → Setup_TFG_ILI9488.h
 *   - MFRC522 (solo si USE_RFID 1)
 */

#include "BluetoothSerial.h"
#include "config_pins.h"
#include "display_ui.h"
#include "simon_game.h"

#if USE_RFID
#include "rfid_game.h"
#endif

#if !defined(CONFIG_BT_ENABLED) || !defined(CONFIG_BLUEDROID_ENABLED)
#error "Activa Bluetooth en la placa ESP32"
#endif

enum AppMode {
  MODE_IDLE,
  MODE_SIMON
#if USE_RFID
  , MODE_RFID
#endif
};

BluetoothSerial SerialBT;
DisplayUI display;
SimonGame simon;
#if USE_RFID
RfidGame rfid;
#endif

AppMode appMode = MODE_IDLE;
const char *BT_DEVICE_NAME = "ESP32_Simon_TFG";
const unsigned long DEBOUNCE_START_MS = 50;

bool readButtonPress(int pin) {
  static unsigned long lastChange[40] = {0};
  static bool stableState[40] = {true};
  static bool lastReading[40] = {true};

  if (pin < 0 || pin >= 40) return false;

  bool reading = digitalRead(pin);
  if (reading != lastReading[pin]) {
    lastChange[pin] = millis();
    lastReading[pin] = reading;
  }
  if ((millis() - lastChange[pin]) > DEBOUNCE_START_MS) {
    if (reading != stableState[pin]) {
      stableState[pin] = reading;
      if (stableState[pin] == LOW) return true;
    }
  }
  return false;
}

void goIdle() {
  appMode = MODE_IDLE;
  display.drawIdleScreen();
#if USE_RFID
  Serial.println("[TFG] Espera: GPIO14=Simon  GPIO13=Tarjetas");
#else
  Serial.println("[TFG] MODO PRUEBA — solo Simon. GPIO14=iniciar  (serie: S)");
#endif
}

void setup() {
  Serial.begin(115200);
  randomSeed(esp_random());

  pinMode(PIN_START_SIMON, INPUT_PULLUP);
#if USE_RFID
  pinMode(PIN_START_RFID, INPUT_PULLUP);
#endif

  if (!SerialBT.begin(BT_DEVICE_NAME)) {
    Serial.println("[BT] Error al iniciar Bluetooth");
    while (true) delay(1000);
  }

  // Primero solo pantalla + Simón (menos consumo). Luego RFID/DFPlayer.
  display.begin();
  simon.begin(&display, &SerialBT);
  goIdle();
  delay(300);

#if USE_RFID
  Serial.println("[TFG] Iniciando RFID + DFPlayer...");
  rfid.begin(&display, &SerialBT);
  display.claimSpi();
  goIdle();
  Serial.println("[TFG] Arranque completo — ya puedes usar los botones.");
#endif

  Serial.printf("[BT] %s\n", BT_DEVICE_NAME);
#if TFG_MODO_PRUEBA
  Serial.println("[TFG] MODO PRUEBA: Simon + TFT (sin RFID/DFPlayer)");
#endif
  Serial.println("  GPIO 14 = iniciar Simon Dice");
#if USE_RFID
  Serial.println("  GPIO 13 = iniciar Tarjetas");
  Serial.println("  Serie: L=registrar RFID  S=Simon  T=Tarjetas");
#else
  Serial.println("  Serie: S=Simon");
#endif
}

void loop() {
  if (Serial.available()) {
    char c = Serial.read();
#if USE_RFID
    if (c == 'R' || c == 'r') {
      if (appMode == MODE_RFID) rfid.replayCurrentSound();
    }
    if (c == 'L' || c == 'l') {
      appMode = MODE_RFID;
      rfid.startLearnMode();
    }
    if (c == 'T' || c == 't') {
      appMode = MODE_RFID;
      rfid.start();
    }
#endif
    if (c == 'S' || c == 's') {
      appMode = MODE_SIMON;
      simon.start();
    }
  }

  switch (appMode) {
    case MODE_IDLE:
      if (readButtonPress(PIN_START_SIMON)) {
        Serial.println("[TFG] Inicio Simon (GPIO14)");
        appMode = MODE_SIMON;
        simon.start();
      }
#if USE_RFID
      else if (readButtonPress(PIN_START_RFID)) {
        Serial.println("[TFG] Inicio Tarjetas (GPIO13)");
        appMode = MODE_RFID;
        rfid.start();
      }
#endif
      break;

    case MODE_SIMON:
      if (readButtonPress(PIN_START_SIMON)) {
        Serial.println("[TFG] Salida Simon (GPIO14) -> menu");
        simon.quitToMenu();
        goIdle();
        break;
      }
#if USE_RFID
      if (readButtonPress(PIN_START_RFID)) {
        Serial.println("[TFG] Cambio a Tarjetas — salida Simon");
        simon.quitToMenu(false);
        goIdle();
        break;
      }
#endif
      simon.loop();
      if (simon.isFinished()) {
        goIdle();
      }
      break;

#if USE_RFID
    case MODE_RFID:
      if (readButtonPress(PIN_START_RFID)) {
        Serial.println("[TFG] Salida Tarjetas (GPIO13) -> menu");
        rfid.quitToMenu();
        goIdle();
        break;
      }
      if (readButtonPress(PIN_START_SIMON)) {
        Serial.println("[TFG] Cambio a Simon — salida Tarjetas");
        rfid.quitToMenu();
        goIdle();
        break;
      }
      rfid.loop();
      if (rfid.exitMenu) {
        rfid.exitMenu = false;
        goIdle();
      }
      break;
#endif
  }

  delay(5);
}
