#pragma once

#include <MFRC522.h>
#include <SPI.h>
#include <Preferences.h>
#include <string.h>
#include "BluetoothSerial.h"
#include "animal_sounds.h"
#include "config_pins.h"
#include "display_ui.h"

struct AnimalCard {
  const char *name;
  byte uid[10];   // MIFARE: 4 o 7 bytes
  byte uidLen;
  bool configured;
  uint32_t uidDecimal;
};

// UIDs de tus tarjetas MIFARE (leídos con rfid_test) — orden: Perro,Vaca,Rana,Gallo,Gato
static const byte PRESET_UID[NUM_ANIMALS][7] = {
    {0x1D, 0x65, 0x3F, 0x1E, 0x00, 0x00, 0x03},  // Perro
    {0x1D, 0x3F, 0x1C, 0x1E, 0x00, 0x00, 0x03},  // Vaca
    {0x1D, 0x1B, 0x6A, 0x1F, 0x00, 0x00, 0x03},  // Rana
    {0x1D, 0xE9, 0xE2, 0x1D, 0x00, 0x00, 0x03},  // Gallo
    {0x1D, 0x74, 0xEE, 0x1D, 0x00, 0x00, 0x03},  // Gato
};
static const byte PRESET_UID_LEN = 7;

class RfidGame {
 public:
  DisplayUI *display = nullptr;
  BluetoothSerial *bt = nullptr;
  MFRC522 mfrc522 = MFRC522(RFID_SS_PIN, RFID_RST_PIN);

  AnimalCard animals[NUM_ANIMALS] = {
      {"Perro", {0}, 0, false, 0},
      {"Vaca",  {0}, 0, false, 0},
      {"Rana",  {0}, 0, false, 0},
      {"Gallo", {0}, 0, false, 0},
      {"Gato",  {0}, 0, false, 0},
  };

  int order[NUM_ANIMALS];
  int currentLevel = 0;  // 1..NUM_ANIMALS durante el juego
  int targetIndex = 0;
  int hits = 0;
  int tries = 0;
  int wrongAttempts = 0;
  int consecutiveFails = 0;
  int animalHits[NUM_ANIMALS] = {0};
  int animalMisses[NUM_ANIMALS] = {0};
  int lastFailAnimal = -1;
  int lastWrongCard = -1;
  unsigned long gameStartMs = 0;
  unsigned long roundStartMs = 0;
  bool active = false;
  bool exitMenu = false;
  int learnIndex = -1;

  void begin(DisplayUI *ui, BluetoothSerial *serialBt) {
    display = ui;
    bt = serialBt;

    pinMode(RFID_SS_PIN, OUTPUT);
    digitalWrite(RFID_SS_PIN, HIGH);
    pinMode(TFT_CS_PIN, OUTPUT);
    digitalWrite(TFT_CS_PIN, HIGH);
    pinMode(RFID_RST_PIN, OUTPUT);

    Serial.println("[RFID] SPI...");
    SPI.begin(TFT_SCK_PIN, 19, TFT_MOSI_PIN, -1);
    digitalWrite(RFID_SS_PIN, HIGH);
    digitalWrite(TFT_CS_PIN, HIGH);

    Serial.println("[RFID] Reset + PCD_Init...");
    hardResetReader();
    byte v = mfrc522.PCD_ReadRegister(mfrc522.VersionReg);
    digitalWrite(RFID_SS_PIN, HIGH);
    digitalWrite(TFT_CS_PIN, HIGH);
    if (display != nullptr) display->claimSpi();

    Serial.printf("[RFID] VersionReg=0x%02X ", v);
    if (v == 0x00 || v == 0xFF) {
      Serial.println("(FALLO — sin comunicacion SPI; revisa cables)");
    } else {
      // 0x91/0x92 = NXP original; 0xB2 y otros = clones (tambien validos)
      Serial.println("(OK — lector responde)");
    }

    Serial.println("[RFID] DFPlayer...");
    initSpeaker();
    if (display != nullptr) display->claimSpi();

    loadPresetUids();
    Serial.println("[RFID] Listo. GPIO13 = Tarjetas (registra si hace falta).");
    Serial.println("[RFID] Serie: L = registrar las 5 tarjetas nuevas.");
  }

  void hardResetReader() {
    digitalWrite(TFT_CS_PIN, HIGH);
    digitalWrite(RFID_SS_PIN, HIGH);
    digitalWrite(RFID_RST_PIN, LOW);
    delay(50);
    digitalWrite(RFID_RST_PIN, HIGH);
    delay(50);
    mfrc522.PCD_Init();
    mfrc522.PCD_SetAntennaGain(mfrc522.RxGain_max);
    // Antena ON explícita
    mfrc522.PCD_AntennaOn();
  }

  void prepareRfidSpi() {
    digitalWrite(TFT_CS_PIN, HIGH);
  }

  void releaseSpiBus() {
    digitalWrite(RFID_SS_PIN, HIGH);
    digitalWrite(TFT_CS_PIN, HIGH);
    if (display != nullptr) display->claimSpi();
  }

  bool readerAlive() {
    digitalWrite(TFT_CS_PIN, HIGH);
    digitalWrite(RFID_SS_PIN, HIGH);
    byte v = mfrc522.PCD_ReadRegister(mfrc522.VersionReg);
    return (v != 0x00 && v != 0xFF);
  }

  void armAntenna() {
    digitalWrite(TFT_CS_PIN, HIGH);
    // Tras la TFT los registros RF a veces se corrompen aunque VersionReg siga en 0xB2
    mfrc522.PCD_AntennaOn();
    mfrc522.PCD_SetAntennaGain(mfrc522.RxGain_max);
  }

  void ensureReader() {
    if (!readerAlive()) {
      Serial.println("[RFID] Sin respuesta SPI → reinicio lector");
      hardResetReader();
    } else {
      armAntenna();
    }
  }

  // Detección más agresiva (clones 0xB2 + SPI compartido con TFT)
  bool tryReadCard() {
    prepareRfidSpi();
    digitalWrite(TFT_CS_PIN, HIGH);
    armAntenna();

    if (mfrc522.PICC_IsNewCardPresent() || mfrc522.PICC_IsNewCardPresent()) {
      if (mfrc522.PICC_ReadCardSerial()) return true;
      if (mfrc522.PICC_ReadCardSerial()) return true;
    }

    byte atqa[2];
    byte atqaLen = sizeof(atqa);
    MFRC522::StatusCode st = mfrc522.PICC_WakeupA(atqa, &atqaLen);
    if (st == MFRC522::STATUS_OK || st == MFRC522::STATUS_COLLISION) {
      if (mfrc522.PICC_ReadCardSerial()) return true;
    }

    atqaLen = sizeof(atqa);
    st = mfrc522.PICC_RequestA(atqa, &atqaLen);
    if (st == MFRC522::STATUS_OK || st == MFRC522::STATUS_COLLISION) {
      if (mfrc522.PICC_ReadCardSerial()) return true;
    }

    return false;
  }

  // Como Simón: un botón inicia todo (registro automático si hace falta)
  void start() {
    hits = 0;
    tries = 0;
    wrongAttempts = 0;
    consecutiveFails = 0;
    currentLevel = 0;
    lastFailAnimal = -1;
    lastWrongCard = -1;
    for (int i = 0; i < NUM_ANIMALS; i++) {
      animalHits[i] = 0;
      animalMisses[i] = 0;
    }
    gameStartMs = millis();
    active = true;
    exitMenu = false;
    learnIndex = -1;

    if (!allConfigured()) {
      Serial.println("[RFID] Tarjetas no registradas → registro en pantalla");
      startLearnMode();
      return;
    }
    beginPlaySession();
  }

  void stop() {
    active = false;
    exitMenu = true;
    learnIndex = -1;
    speakerOff();
  }

  /** Salir al menu con el mismo boton INICIO (GPIO13). */
  void quitToMenu() {
    if (active && learnIndex < 0 && (currentLevel > 0 || tries > 0)) {
      sendSessionBluetooth(0);
    }
    if (display && active) {
      display->showFeedback(false, "Vuelta al menu");
      delay(400);
    }
    stop();
  }

  void replayCurrentSound() {
    if (!active || learnIndex >= 0) return;
    if (!allConfigured() || currentLevel < 1) return;
    Serial.printf("[RFID] Repetir sonido: %s\n", animals[targetIndex].name);
    if (display) {
      display->drawRfidLevelScreen(currentLevel, NUM_ANIMALS, animals[targetIndex].name,
                                   "Reproduciendo sonido...", hits, wrongAttempts);
    }
    playAnimalSound(targetIndex);
    if (display) {
      display->drawRfidLevelScreen(currentLevel, NUM_ANIMALS, animals[targetIndex].name,
                                   "Pasa la tarjeta", hits, wrongAttempts);
    }
    armAntenna();
    roundStartMs = millis();
  }

  void loop() {
    if (!active) return;

    if (learnIndex >= 0) {
      pollLearnCard();
      return;
    }

    if (!allConfigured() || currentLevel < 1) return;

    prepareRfidSpi();
    ensureReader();

    if (!tryReadCard()) {
      releaseSpiBus();
      static unsigned long lastWaitLog = 0;
      if (millis() - lastWaitLog > 4000) {
        lastWaitLog = millis();
        prepareRfidSpi();
        byte v = mfrc522.PCD_ReadRegister(mfrc522.VersionReg);
        Serial.printf("[RFID] Esperando tarjeta... VersionReg=0x%02X (acercar 1cm al centro)\n", v);
        // Reinit completo cada 4 s por si la TFT dejó la antena mal
        hardResetReader();
        releaseSpiBus();
      }
      return;
    }

    printUid("[RFID] Tarjeta detectada");
    tries++;
    int matched = findAnimalIndex();
    bool correct = (matched == targetIndex);
    unsigned long responseMs = millis() - roundStartMs;

    mfrc522.PICC_HaltA();
    mfrc522.PCD_StopCrypto1();
    releaseSpiBus();

    if (display) {
      if (correct) {
        display->showFeedback(true, animals[targetIndex].name);
      } else {
        char msg[48];
        if (matched >= 0) {
          snprintf(msg, sizeof(msg), "Era: %s", animals[targetIndex].name);
        } else {
          snprintf(msg, sizeof(msg), "Tarjeta no registrada");
        }
        display->showFeedback(false, msg);
      }
    }

    if (correct) {
      animalHits[targetIndex]++;
      hits++;
      consecutiveFails = 0;
      Serial.printf("[RFID] Acierto nivel %d — %s (%lu ms)\n",
                    currentLevel, animals[targetIndex].name, responseMs);

      if (currentLevel >= NUM_ANIMALS) {
        if (display) display->showFeedback(true, "¡Todos los animales!");
        Serial.println("[RFID] Partida completada.");
        delay(800);
        sendSessionBluetooth(1);
        stop();
        return;
      }
      delay(400);
      playNextLevel();
      return;
    }

    wrongAttempts++;
    consecutiveFails++;
    animalMisses[targetIndex]++;
    lastFailAnimal = targetIndex;
    lastWrongCard = matched;
    Serial.printf("[RFID] Fallo (%d seguidos). Esperaba: %s\n",
                  consecutiveFails, animals[targetIndex].name);

    if (consecutiveFails >= MAX_CONSECUTIVE_FAILS) {
      if (display) display->showFeedback(false, "3 fallos seguidos");
      delay(800);
      sendSessionBluetooth(0);
      stop();
      return;
    }

    delay(400);
    playCurrentLevel();
  }

  // Opcional: serie 'L' borra registro y vuelve a pedir las 5 tarjetas
  void startLearnMode() {
    Preferences prefs;
    prefs.begin("tfg_rfid", false);
    prefs.clear();
    prefs.end();
    for (int i = 0; i < NUM_ANIMALS; i++) {
      animals[i].configured = false;
      animals[i].uidLen = 0;
      memset(animals[i].uid, 0, sizeof(animals[i].uid));
    }

    learnIndex = 0;
    active = true;
    Serial.println("[RFID] Registro nuevo. Orden:");
    for (int i = 0; i < NUM_ANIMALS; i++) {
      Serial.printf("  %d -> %s\n", i + 1, animals[i].name);
    }
    showLearnStep();
  }

 private:
  void loadPresetUids() {
    // Cargar UIDs que leíste con rfid_test (y guardar en flash)
    for (int i = 0; i < NUM_ANIMALS; i++) {
      animals[i].uidLen = PRESET_UID_LEN;
      memcpy(animals[i].uid, PRESET_UID[i], PRESET_UID_LEN);
      animals[i].uidDecimal = uidToDecBE(animals[i].uid, animals[i].uidLen);
      animals[i].configured = true;
      Serial.printf("[RFID] %s =", animals[i].name);
      for (byte b = 0; b < animals[i].uidLen; b++) {
        Serial.printf(" %02X", animals[i].uid[b]);
      }
      Serial.println();
    }
    persistUids();
    Serial.println("[RFID] UIDs listos. GPIO13 = jugar (orden aleatorio).");
    Serial.println("[RFID] Serie L = volver a registrar a mano si hace falta.");
  }

  void persistUids() {
    Preferences prefs;
    prefs.begin("tfg_rfid", false);
    for (int i = 0; i < NUM_ANIMALS; i++) {
      char key[8];
      snprintf(key, sizeof(key), "u%d", i);
      prefs.putBytes(key, animals[i].uid, animals[i].uidLen);
    }
    prefs.putBool("ok", true);
    prefs.end();
    Serial.println("[RFID] UIDs guardados (sobreviven al RST).");
  }

  static uint32_t uidToDecBE(const byte *uid, byte len) {
    uint32_t v = 0;
    for (byte i = 0; i < len && i < 4; i++) {
      v = (v << 8) | uid[i];
    }
    return v;
  }

  static uint32_t uidToDecLE(const byte *uid, byte len) {
    uint32_t v = 0;
    for (byte i = 0; i < len && i < 4; i++) {
      v |= ((uint32_t)uid[i]) << (8 * i);
    }
    return v;
  }

  void beginPlaySession() {
    // Baraja con RNG hardware del ESP32 (no Arduino random, que se repetía)
    static int lastFirst = -1;
    for (int attempt = 0; attempt < 8; attempt++) {
      for (int i = 0; i < NUM_ANIMALS; i++) {
        order[i] = i;
      }
      for (int i = NUM_ANIMALS - 1; i > 0; i--) {
        int j = (int)(esp_random() % (uint32_t)(i + 1));
        int tmp = order[i];
        order[i] = order[j];
        order[j] = tmp;
      }
      if (order[0] != lastFirst || NUM_ANIMALS < 2) break;
    }
    lastFirst = order[0];

    currentLevel = 0;
    Serial.print("[RFID] Nueva partida — orden: ");
    for (int i = 0; i < NUM_ANIMALS; i++) {
      if (i) Serial.print(" -> ");
      Serial.print(animals[order[i]].name);
    }
    Serial.println();
    playNextLevel();
  }

  void playNextLevel() {
    currentLevel++;
    if (currentLevel > NUM_ANIMALS) {
      sendSessionBluetooth(1);
      stop();
      return;
    }
    playCurrentLevel();
  }

  void playCurrentLevel() {
    targetIndex = order[currentLevel - 1];
    roundStartMs = millis();

    Serial.printf("[RFID] Nivel %d/%d — sonido: %s\n",
                  currentLevel, NUM_ANIMALS, animals[targetIndex].name);

    if (display) {
      display->drawRfidLevelScreen(currentLevel, NUM_ANIMALS, animals[targetIndex].name,
                                   "Reproduciendo sonido...", hits, wrongAttempts);
    }
    // Reiniciar RFID ANTES del audio (si se hace después, a veces corta el DFPlayer)
    hardResetReader();
    delay(150);
    playAnimalSound(targetIndex);

    if (display) {
      display->drawRfidLevelScreen(currentLevel, NUM_ANIMALS, animals[targetIndex].name,
                                   "Pasa la tarjeta", hits, wrongAttempts);
    }
    armAntenna();
    roundStartMs = millis();
  }

  void showLearnStep() {
    Serial.printf("[RFID] Acerca tarjeta: %s\n", animals[learnIndex].name);
    Serial.println("[RFID] (IRQ del RC522 sin cable; tarjeta en el centro 1-2 s)");
    if (display) {
      display->drawRfidRegisterScreen(learnIndex + 1, NUM_ANIMALS, animals[learnIndex].name);
    }
    hardResetReader();
  }

  void pollLearnCard() {
    static unsigned long lastWaitLog = 0;
    if (!tryReadCard()) {
      releaseSpiBus();
      if (millis() - lastWaitLog > 3000) {
        lastWaitLog = millis();
        prepareRfidSpi();
        byte v = mfrc522.PCD_ReadRegister(mfrc522.VersionReg);
        Serial.printf("[RFID] Esperando %s... VersionReg=0x%02X\n",
                      animals[learnIndex].name, v);
        if (v == 0x00 || v == 0xFF) {
          hardResetReader();
        } else {
          armAntenna();
        }
        releaseSpiBus();
      }
      return;
    }
    saveLearnedCard(learnIndex);
    mfrc522.PICC_HaltA();
    mfrc522.PCD_StopCrypto1();
    releaseSpiBus();
  }

  bool allConfigured() const {
    for (int i = 0; i < NUM_ANIMALS; i++) {
      if (!animals[i].configured) return false;
    }
    return true;
  }

  int findAnimalIndex() const {
    Serial.print("[RFID] UID leido");
    for (byte i = 0; i < mfrc522.uid.size; i++) {
      Serial.printf(" %02X", mfrc522.uid.uidByte[i]);
    }
    Serial.println();

    for (int i = 0; i < NUM_ANIMALS; i++) {
      if (!animals[i].configured) continue;
      if (uidMatches(animals[i], mfrc522.uid.uidByte, mfrc522.uid.size)) {
        return i;
      }
    }
    return -1;
  }

  static bool uidMatches(const AnimalCard &a, const byte *raw, byte rawLen) {
    if (a.uidLen == rawLen) {
      for (byte j = 0; j < rawLen; j++) {
        if (a.uid[j] != raw[j]) return false;
      }
      return true;
    }
    // A veces el RC522 solo entrega 4 bytes del UID de 7
    const byte n = (a.uidLen < rawLen) ? a.uidLen : rawLen;
    if (n < 4) return false;
    for (byte j = 0; j < 4; j++) {
      if (a.uid[j] != raw[j]) return false;
    }
    return true;
  }

  bool uidAlreadyUsed() const {
    for (int i = 0; i < NUM_ANIMALS; i++) {
      if (!animals[i].configured) continue;
      if (uidMatches(animals[i], mfrc522.uid.uidByte, mfrc522.uid.size)) {
        return true;
      }
    }
    return false;
  }

  void saveLearnedCard(int index) {
    if (uidAlreadyUsed()) {
      Serial.println("[RFID] Esa tarjeta ya esta registrada. Usa otra.");
      if (display) {
        display->showFeedback(false, "Tarjeta repetida");
        showLearnStep();
      }
      return;
    }

    animals[index].uidLen = mfrc522.uid.size;
    if (animals[index].uidLen > sizeof(animals[index].uid)) {
      animals[index].uidLen = sizeof(animals[index].uid);
    }
    for (byte i = 0; i < animals[index].uidLen; i++) {
      animals[index].uid[i] = mfrc522.uid.uidByte[i];
    }
    animals[index].uidDecimal = uidToDecBE(animals[index].uid, animals[index].uidLen);
    animals[index].configured = true;
    Serial.printf("[RFID] Guardado %s ->", animals[index].name);
    for (byte i = 0; i < animals[index].uidLen; i++) {
      Serial.printf(" %02X", animals[index].uid[i]);
    }
    Serial.println();

    if (display) {
      display->showFeedback(true, animals[index].name);
    }

    learnIndex++;
    if (learnIndex >= NUM_ANIMALS) {
      learnIndex = -1;
      persistUids();
      Serial.println("[RFID] Registro completo → empieza el juego");
      if (display) {
        display->showFeedback(true, "¡Listo! Empieza el juego");
      }
      delay(400);
      beginPlaySession();
    } else {
      showLearnStep();
    }
  }

  void printUid(const char *prefix) {
    if (prefix != nullptr && prefix[0] != '\0') {
      Serial.print(prefix);
      Serial.print(' ');
    }
    Serial.print("UID: ");
    for (byte i = 0; i < mfrc522.uid.size; i++) {
      if (mfrc522.uid.uidByte[i] < 0x10) Serial.print('0');
      Serial.print(mfrc522.uid.uidByte[i], HEX);
      if (i + 1 < mfrc522.uid.size) Serial.print(':');
    }
    Serial.println();
  }

  void sendSessionBluetooth(int completed) {
    unsigned long totalMs = millis() - gameStartMs;
    char line[160];
    int pos = snprintf(line, sizeof(line), "T,%lu,%d,%d,%d,%d",
                       totalMs, hits, wrongAttempts, tries, completed);
    if (pos < 0 || pos >= (int)sizeof(line)) return;

    pos += snprintf(line + pos, sizeof(line) - pos, "|AH=");
    for (int i = 0; i < NUM_ANIMALS && pos < (int)sizeof(line) - 4; i++) {
      if (i > 0) line[pos++] = ',';
      pos += snprintf(line + pos, sizeof(line) - pos, "%d", animalHits[i]);
    }
    pos += snprintf(line + pos, sizeof(line) - pos, "|AM=");
    for (int i = 0; i < NUM_ANIMALS && pos < (int)sizeof(line) - 4; i++) {
      if (i > 0) line[pos++] = ',';
      pos += snprintf(line + pos, sizeof(line) - pos, "%d", animalMisses[i]);
    }
    pos += snprintf(line + pos, sizeof(line) - pos, "|WF=%d|WC=%d",
                    lastFailAnimal, lastWrongCard);

    Serial.printf("[RFID] Partida Tarjetas: %s\n", line);
    if (bt && bt->hasClient()) {
      bt->println(line);
      Serial.printf("[BT] Partida Tarjetas enviada: %s\n", line);
    } else {
      Serial.printf("[BT] Sin cliente. Partida Tarjetas: %s\n", line);
    }
  }
};
