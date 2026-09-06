#pragma once

#include <Arduino.h>
#include "config_pins.h"

#if USE_DFPLAYER
#include "dfplayer.h"
#endif

// 5 animales del juego Tarjetas
#define NUM_ANIMALS 5

static const char *ANIMAL_NAMES[] = {
    "Perro", "Vaca", "Rana", "Gallo", "Gato"};

// Pistas DFPlayer: 001.mp3 … 005.mp3 en la raíz de la microSD
static const int ANIMAL_TRACK[] = {1, 2, 3, 4, 5};

// Tiempo de escucha por animal (ms). Vaca más larga porque el MP3 dura ~1 s.
static const unsigned long ANIMAL_PLAY_MS[] = {2800, 3800, 3000, 2800, 2800};

struct ToneNote {
  int freqHz;
  int durationMs;
};

inline void speakerOff() {
#if USE_DFPLAYER
  if (gDfPlayer.ready) {
    gDfPlayer.stop();
  }
#else
#if ESP_ARDUINO_VERSION >= ESP_ARDUINO_VERSION_VAL(3, 0, 0)
  ledcWriteTone(SPEAKER_PIN, 0);
  ledcDetach(SPEAKER_PIN);
#else
  ledcWriteTone(0, 0);
  ledcDetachPin(SPEAKER_PIN);
#endif
  pinMode(SPEAKER_PIN, OUTPUT);
  digitalWrite(SPEAKER_PIN, LOW);
#endif
}

inline void playNote(int freqHz, int durationMs) {
#if USE_DFPLAYER
  (void)freqHz;
  delay(durationMs);
  return;
#else
  if (freqHz <= 0) {
    delay(durationMs);
    return;
  }
#if ESP_ARDUINO_VERSION >= ESP_ARDUINO_VERSION_VAL(3, 0, 0)
  ledcAttach(SPEAKER_PIN, freqHz, 8);
  ledcWriteTone(SPEAKER_PIN, freqHz);
  delay(durationMs);
  ledcWriteTone(SPEAKER_PIN, 0);
  ledcDetach(SPEAKER_PIN);
#else
  ledcAttachPin(SPEAKER_PIN, 0);
  ledcWriteTone(0, freqHz);
  delay(durationMs);
  ledcWriteTone(0, 0);
  ledcDetachPin(SPEAKER_PIN);
#endif
  pinMode(SPEAKER_PIN, OUTPUT);
  digitalWrite(SPEAKER_PIN, LOW);
#endif
}

inline void playSequence(const ToneNote *notes, int count) {
  for (int i = 0; i < count; i++) {
    playNote(notes[i].freqHz, notes[i].durationMs);
    delay(40);
  }
}

inline void playAnimalToneFallback(int animalIndex) {
  switch (animalIndex) {
    case 0: {
      const ToneNote seq[] = {{280, 90}, {0, 50}, {320, 90}, {0, 50}, {280, 120}};
      playSequence(seq, 5);
      break;
    }
    case 1: {
      const ToneNote seq[] = {
          {140, 220}, {0, 80}, {160, 260}, {0, 100}, {130, 320}, {0, 120}, {150, 380}};
      playSequence(seq, 7);
      break;
    }
    case 2: {
      const ToneNote seq[] = {
          {380, 130}, {0, 70}, {420, 150}, {0, 80}, {400, 170},
          {0, 90}, {450, 200}, {0, 60}, {410, 180}};
      playSequence(seq, 9);
      break;
    }
    case 3: {
      const ToneNote seq[] = {{330, 120}, {440, 120}, {550, 160}, {660, 200}};
      playSequence(seq, 4);
      break;
    }
    case 4: {
      const ToneNote seq[] = {{700, 100}, {900, 140}, {750, 120}};
      playSequence(seq, 3);
      break;
    }
  }
}

inline void playAnimalSound(int animalIndex) {
  if (animalIndex < 0 || animalIndex >= NUM_ANIMALS) return;

#if USE_DFPLAYER
  if (!gDfPlayer.ready) {
    Serial.println("[Audio] DFPlayer no listo");
    return;
  }
  const int track = ANIMAL_TRACK[animalIndex];
  gDfPlayer.setVolume(30);
  gDfPlayer.playTrack(track);
  Serial.printf("[Audio] Pista %03d — %s (vol 30, %lu ms)\n",
                track, ANIMAL_NAMES[animalIndex], ANIMAL_PLAY_MS[animalIndex]);
  delay(ANIMAL_PLAY_MS[animalIndex]);
#else
  playAnimalToneFallback(animalIndex);
  Serial.printf("[Audio] Tono — %s\n", ANIMAL_NAMES[animalIndex]);
#endif
}

inline void initSpeaker() {
#if USE_DFPLAYER
  gDfPlayer.begin();
#else
  pinMode(SPEAKER_PIN, OUTPUT);
  digitalWrite(SPEAKER_PIN, LOW);
  Serial.println("[Audio] Modo buzzer (USE_DFPLAYER=0)");
#endif
}
