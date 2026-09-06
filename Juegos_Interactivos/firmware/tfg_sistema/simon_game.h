#pragma once

#include "BluetoothSerial.h"
#include "config_pins.h"
#include "display_ui.h"

static const int MAX_LEVEL = 4;

static const unsigned long FLASH_ON_MS = 800;
static const unsigned long FLASH_OFF_MS = 400;
static const unsigned long PAUSE_BETWEEN_SEQUENCE_MS = 500;
static const unsigned long PAUSE_BETWEEN_ROUNDS_MS = 1200;
static const unsigned long PAUSE_BEFORE_PLAYER_MS = 1500;
static const unsigned long PAUSE_AFTER_PRESS_MS = 800;
static const unsigned long PAUSE_AFTER_FAIL_MS = 1500;
static const unsigned long INPUT_TIMEOUT_MS = 25000;
static const unsigned long DEBOUNCE_MS = 50;
static const unsigned long VICTORY_LED_MS = 5000;

enum SimonState {
  SIMON_IDLE,
  SIMON_SHOW_SEQUENCE,
  SIMON_PLAYER_TURN,
  SIMON_LEVEL_OK,
  SIMON_GAME_OVER,
  SIMON_EXIT_MENU
};

class SimonGame {
 public:
  DisplayUI *display = nullptr;
  BluetoothSerial *bt = nullptr;

  SimonState state = SIMON_IDLE;
  int sequence[MAX_LEVEL];
  int currentLevel = 0;
  int inputIndex = 0;
  int patternsHit = 0;
  int patternsMissed = 0;
  int consecutiveFails = 0;
  int levelReached = 0;
  int colorHits[NUM_COLORS] = {0};
  int colorMisses[NUM_COLORS] = {0};
  struct LevelRecord {
    int attempts = 0;
    int completed = 0;
    int lastFailExpected = -1;
    int lastFailPressed = -1;
    char seq[MAX_LEVEL + 1] = {0};
  };
  LevelRecord levelStats[MAX_LEVEL];
  unsigned long gameStartMs = 0;
  unsigned long lastInputMs = 0;

  void begin(DisplayUI *ui, BluetoothSerial *serialBt) {
    display = ui;
    bt = serialBt;
    setupPins();
    allColorsOff();
  }

  void start() {
    resetStats();
    allColorsOff();
    for (int r = 0; r < 2; r++) {
      for (int i = 0; i < NUM_COLORS; i++) {
        flashColor(i, 80);
      }
    }
    if (display) {
      display->drawSimonScreen(1);
    }
    beginLevel(1);
  }

  void forceExit() { quitToMenu(false); }

  /** Salir al menu (mismo boton INICIO). Si sendStats, envia la partida parcial por Bluetooth. */
  void quitToMenu(bool sendStats = true) {
    if (sendStats && state != SIMON_EXIT_MENU && currentLevel >= 1) {
      int expected = -1;
      if (inputIndex >= 0 && inputIndex < currentLevel) {
        expected = sequence[inputIndex];
      }
      sendSessionBluetooth(expected, -1, 0);
    }
    allColorsOff();
    if (display) {
      display->showFeedback(false, "Vuelta al menu");
    }
    state = SIMON_EXIT_MENU;
  }

  void loop() {
    switch (state) {
      case SIMON_IDLE:
        // Tras fallos: el arranque se hace desde el botón GPIO14 en tfg_sistema.ino
        break;

      case SIMON_SHOW_SEQUENCE:
        showSequence();
        break;

      case SIMON_PLAYER_TURN: {
        int pressed = pollColorButton();
        if (pressed >= 0) {
          logColorButtonPress(pressed);
          if (display) {
            display->showButtonPress(COLOR_NAMES[pressed]);
          }
          if (pressed != sequence[inputIndex]) {
            onFailRestart(pressed);
            break;
          }
          Serial.println("[Simon] Acierto");
          if (pressed >= 0 && pressed < NUM_COLORS) {
            colorHits[pressed]++;
          }
          if (display) {
            display->drawSimonScreen(currentLevel);
          }
          delay(PAUSE_AFTER_PRESS_MS);
          lastInputMs = millis();
          inputIndex++;
          if (inputIndex >= currentLevel) {
            onLevelComplete();
          }
        } else if (millis() - lastInputMs > INPUT_TIMEOUT_MS) {
          onFailRestart(-1);
        }
        break;
      }

      case SIMON_LEVEL_OK:
        beginLevel(currentLevel + 1);
        break;

      case SIMON_GAME_OVER:
        finishGame();
        break;

      default:
        break;
    }
  }

  bool isFinished() const { return state == SIMON_EXIT_MENU; }

 private:
  void colorPinOff(int index) {
    pinMode(PIN_COLOR[index], OUTPUT);
    digitalWrite(PIN_COLOR[index], LOW);
  }

  void setColorsAsOutput() {
    for (int i = 0; i < NUM_COLORS; i++) colorPinOff(i);
  }

  void setupPins() {
    setColorsAsOutput();
    pinMode(PIN_START_SIMON, INPUT_PULLUP);
  }

  void allColorsOff() { setColorsAsOutput(); }

  void allColorsOn() {
    setColorsAsOutput();
    for (int i = 0; i < NUM_COLORS; i++) digitalWrite(PIN_COLOR[i], HIGH);
  }

  void flashColor(int index, unsigned long durationMs) {
    if (index < 0 || index >= NUM_COLORS) return;
    allColorsOff();
    digitalWrite(PIN_COLOR[index], HIGH);
    delay(durationMs);
    colorPinOff(index);
  }

  bool readColorButtonDebounced(int colorIndex) {
    static unsigned long lastChange[NUM_COLORS] = {0};
    static bool stableState[NUM_COLORS] = {true};
    static bool lastReading[NUM_COLORS] = {true};

    pinMode(PIN_COLOR[colorIndex], INPUT_PULLUP);
    delayMicroseconds(80);
    bool reading = digitalRead(PIN_COLOR[colorIndex]);
    colorPinOff(colorIndex);

    if (reading != lastReading[colorIndex]) {
      lastChange[colorIndex] = millis();
      lastReading[colorIndex] = reading;
    }
    if ((millis() - lastChange[colorIndex]) > DEBOUNCE_MS) {
      if (reading != stableState[colorIndex]) {
        stableState[colorIndex] = reading;
        if (stableState[colorIndex] == LOW) return true;
      }
    }
    return false;
  }

  bool readStartButtonDebounced() {
    static unsigned long lastChange = 0;
    static bool stableState = true;
    static bool lastReading = true;
    bool reading = digitalRead(PIN_START_SIMON);
    if (reading != lastReading) {
      lastChange = millis();
      lastReading = reading;
    }
    if ((millis() - lastChange) > DEBOUNCE_MS) {
      if (reading != stableState) {
        stableState = reading;
        if (stableState == LOW) return true;
      }
    }
    return false;
  }

  int pollColorButton() {
    for (int i = 0; i < NUM_COLORS; i++) {
      if (readColorButtonDebounced(i)) {
        flashColor(i, 500);
        allColorsOff();
        return i;
      }
    }
    allColorsOff();
    return -1;
  }

  void logColorButtonPress(int index) {
    Serial.printf("[Simon] Pulsado: %d=%s (GPIO%d)\n",
                  index, COLOR_NAMES[index], COLOR_GPIO[index]);
  }

  void resetStats() {
    patternsHit = 0;
    patternsMissed = 0;
    consecutiveFails = 0;
    levelReached = 0;
    currentLevel = 0;
    inputIndex = 0;
    for (int i = 0; i < NUM_COLORS; i++) {
      colorHits[i] = 0;
      colorMisses[i] = 0;
    }
    for (int i = 0; i < MAX_LEVEL; i++) {
      levelStats[i].attempts = 0;
      levelStats[i].completed = 0;
      levelStats[i].lastFailExpected = -1;
      levelStats[i].lastFailPressed = -1;
      levelStats[i].seq[0] = '\0';
    }
    gameStartMs = millis();
    state = SIMON_IDLE;
  }

  void beginLevel(int level) {
    currentLevel = level;
    inputIndex = 0;
    sequence[level - 1] = random(0, NUM_COLORS);
    LevelRecord &rec = levelStats[level - 1];
    rec.attempts++;
    for (int i = 0; i < level; i++) {
      rec.seq[i] = '0' + (char)(sequence[i] % 10);
    }
    rec.seq[level] = '\0';
    state = SIMON_SHOW_SEQUENCE;
    if (display) display->drawSimonScreen(level);

    Serial.printf("[Simon] Nivel %d — secuencia: ", level);
    for (int i = 0; i < level; i++) {
      int c = sequence[i];
      Serial.printf("%d=%s(GPIO%d)", c, COLOR_NAMES[c], COLOR_GPIO[c]);
      if (i < level - 1) Serial.print(" -> ");
    }
    Serial.println();
  }

  void showSequence() {
    delay(PAUSE_BETWEEN_ROUNDS_MS);
    for (int i = 0; i < currentLevel; i++) {
      flashColor(sequence[i], FLASH_ON_MS);
      delay(FLASH_OFF_MS);
      if (i < currentLevel - 1) delay(PAUSE_BETWEEN_SEQUENCE_MS);
    }
    delay(PAUSE_BEFORE_PLAYER_MS);
    state = SIMON_PLAYER_TURN;
    lastInputMs = millis();
    inputIndex = 0;
  }

  void stopGameAfterFails() {
    allColorsOff();
    if (display) {
      display->showFeedback(false, "3 fallos seguidos");
    }
    Serial.printf("[Simon] %d fallos seguidos — juego detenido. Vuelta a espera.\n",
                  consecutiveFails);
    state = SIMON_EXIT_MENU;
  }

  void onFailRestart(int pressedColor) {
    patternsMissed++;
    consecutiveFails++;
    int expectedColor = sequence[inputIndex];
    if (expectedColor >= 0 && expectedColor < NUM_COLORS) {
      colorMisses[expectedColor]++;
    }
    if (currentLevel >= 1 && currentLevel <= MAX_LEVEL) {
      LevelRecord &rec = levelStats[currentLevel - 1];
      rec.lastFailExpected = expectedColor;
      rec.lastFailPressed = pressedColor;
    }
    logFailDetail(expectedColor, pressedColor);
    if (display) {
      char msg[56];
      if (pressedColor < 0) {
        snprintf(msg, sizeof(msg), "Esperaba %s", COLOR_NAMES[expectedColor]);
      } else {
        snprintf(msg, sizeof(msg), "Pulsaste %s, era %s",
                 COLOR_NAMES[pressedColor], COLOR_NAMES[expectedColor]);
      }
      display->showFeedback(false, msg);
    }
    setColorsAsOutput();
    for (int k = 0; k < 3; k++) {
      for (int i = 0; i < NUM_COLORS; i++) digitalWrite(PIN_COLOR[i], HIGH);
      delay(150);
      allColorsOff();
      delay(150);
    }
    delay(PAUSE_AFTER_FAIL_MS);
    if (consecutiveFails >= MAX_CONSECUTIVE_FAILS) {
      sendSessionBluetooth(expectedColor, pressedColor, 0);
      stopGameAfterFails();
    } else {
      Serial.println("[Simon] Fallo — vuelta al nivel 1");
      beginLevel(1);
    }
  }

  void logFailDetail(int expectedColor, int pressedColor) {
    if (pressedColor < 0) {
      Serial.printf("[Simon] FALLO nivel %d — esperaba %s (GPIO%d), tiempo agotado\n",
                    currentLevel, COLOR_NAMES[expectedColor], COLOR_GPIO[expectedColor]);
    } else {
      Serial.printf("[Simon] FALLO nivel %d — esperaba %s (GPIO%d), pulsaste %s (GPIO%d)\n",
                    currentLevel, COLOR_NAMES[expectedColor], COLOR_GPIO[expectedColor],
                    COLOR_NAMES[pressedColor], COLOR_GPIO[pressedColor]);
    }
  }

  void onLevelComplete() {
    patternsHit++;
    consecutiveFails = 0;
    levelReached = currentLevel;
    if (currentLevel >= 1 && currentLevel <= MAX_LEVEL) {
      levelStats[currentLevel - 1].completed = 1;
    }
    if (display) {
      char msg[24];
      snprintf(msg, sizeof(msg), "Nivel %d OK", currentLevel);
      display->showFeedback(true, msg);
    }
    if (currentLevel >= MAX_LEVEL) {
      state = SIMON_GAME_OVER;
      return;
    }
    state = SIMON_LEVEL_OK;
  }

  void sendSessionBluetooth(int expectedColor, int pressedColor, int completed) {
    unsigned long durationMs = millis() - gameStartMs;
    char line[256];
    int levelsReport = completed ? levelReached : currentLevel;
    if (levelsReport < 1) levelsReport = 1;

    int pos = snprintf(line, sizeof(line), "S,%lu,%d,%d,%d,%d,%d,%d",
                       durationMs, patternsHit, patternsMissed, levelReached, completed,
                       expectedColor, pressedColor);
    if (pos < 0 || pos >= (int)sizeof(line)) return;

    pos += snprintf(line + pos, sizeof(line) - pos, "|LD=");
    bool firstLevel = true;
    for (int lv = 1; lv <= MAX_LEVEL && pos < (int)sizeof(line) - 24; lv++) {
      LevelRecord &rec = levelStats[lv - 1];
      if (rec.attempts <= 0) continue;
      if (!firstLevel) line[pos++] = ';';
      firstLevel = false;
      pos += snprintf(line + pos, sizeof(line) - pos, "%d,%s,%d,%d,%d,%d",
                      lv, rec.seq, rec.attempts, rec.lastFailExpected,
                      rec.lastFailPressed, rec.completed);
    }

    if (bt && bt->hasClient()) {
      bt->println(line);
      Serial.printf("[BT] Partida Simón enviada: %s\n", line);
    } else {
      Serial.printf("[BT] Sin cliente. Partida Simón: %s\n", line);
    }
    Serial.println(line);
  }

  void finishGame() {
    allColorsOn();
    if (display) display->showFeedback(true, "¡Todos los niveles!");
    Serial.println("[Simon] Completado — LEDs encendidos.");
    delay(VICTORY_LED_MS);
    sendSessionBluetooth(-1, -1, 1);
    allColorsOff();
    state = SIMON_EXIT_MENU;
    Serial.println("[Simon] Vuelta al menu.");
  }
};
