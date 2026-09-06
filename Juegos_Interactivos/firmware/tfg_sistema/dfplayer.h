#pragma once

#include <Arduino.h>
#include "config_pins.h"

// DFPlayer Mini por Serial2 (UART).
//   DFPlayer TX  -> ESP32 GPIO 16 (RX2)
//   DFPlayer RX  <- ESP32 GPIO 17 (TX2)  [1 kΩ en serie]
//   DFPlayer VCC -> 5V
//   DFPlayer GND -> GND
//   Altavoz      -> SPK_1 y SPK_2
//
// microSD FAT32, en la RAÍZ (importante el nombre):
//   001.mp3  002.mp3  003.mp3  004.mp3  005.mp3
// Cópialos uno a uno en ese orden a la SD vacía.

class DfPlayer {
 public:
  bool ready = false;

  void begin() {
    Serial2.begin(9600, SERIAL_8N1, DFPLAYER_RX_PIN, DFPLAYER_TX_PIN);
    delay(1200);
    sendCmd(0x0C, 0, 0);  // reset módulo
    delay(1500);
    sendCmd(0x09, 0, 2);  // fuente TF
    delay(300);
    sendCmd(0x06, 0, 30); // volumen alto uniforme
    delay(200);
    ready = true;
    Serial.println("[DFPlayer] Listo. SD: 001.mp3…005.mp3 en la raíz.");
  }

  void playTrack(int track1Based) {
    if (!ready || track1Based < 1) return;
    sendCmd(0x16, 0, 0);  // stop previo
    delay(100);
    sendCmd(0x06, 0, 30);
    delay(80);
    // Índice en la microSD: 1 = 001.mp3, 2 = 002.mp3…
    sendCmd(0x03, (uint8_t)(track1Based >> 8), (uint8_t)(track1Based & 0xFF));
  }

  void stop() {
    if (!ready) return;
    sendCmd(0x16, 0, 0);
  }

  void setVolume(uint8_t vol0to30) {
    if (!ready) return;
    if (vol0to30 > 30) vol0to30 = 30;
    sendCmd(0x06, 0, vol0to30);
  }

 private:
  void sendCmd(uint8_t cmd, uint8_t argHigh, uint8_t argLow) {
    uint8_t buf[10] = {
        0x7E, 0xFF, 0x06, cmd, 0x00, argHigh, argLow, 0x00, 0x00, 0xEF};
    uint16_t sum = 0xFF + 0x06 + cmd + 0x00 + argHigh + argLow;
    uint16_t checksum = (uint16_t)(0xFFFF - sum + 1);
    buf[7] = (uint8_t)(checksum >> 8);
    buf[8] = (uint8_t)(checksum & 0xFF);
    Serial2.write(buf, 10);
    Serial2.flush();
  }
};

inline DfPlayer gDfPlayer;
