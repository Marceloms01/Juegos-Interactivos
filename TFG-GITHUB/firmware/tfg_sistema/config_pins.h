#pragma once

// =============================================================================
// PINES TFG — ESP32 NodeMCU-32S / Dev Module
// =============================================================================

// --- Simón Dice (LED + botón mismo GPIO) ---
static const int PIN_COLOR[] = {32, 33, 25, 26, 27};
static const int PIN_START_SIMON = 14;   // Botón INICIO Simón Dice
static const int PIN_START_RFID  = 13;   // Botón INICIO Tarjetas
static const int PIN_START = PIN_START_SIMON;  // alias compatibilidad
static const int NUM_COLORS = 5;

// Sin menú táctil: la TFT solo muestra verde/rojo (acierto/fallo)
#ifndef USE_TOUCH
#define USE_TOUCH 0
#endif

// ---------------------------------------------------------------------------
// MODO PRUEBA: 1 = solo Simón + TFT (sin RFID ni DFPlayer)
//             0 = sistema completo (Simón + Tarjetas + DFPlayer)
// ---------------------------------------------------------------------------
#ifndef TFG_MODO_PRUEBA
#define TFG_MODO_PRUEBA 0   // 0 = sistema completo (Simón + Tarjetas + DFPlayer)
#endif

#if TFG_MODO_PRUEBA
#undef USE_RFID
#undef USE_DFPLAYER
#define USE_RFID 0
#define USE_DFPLAYER 0
#else
#ifndef USE_RFID
#define USE_RFID 1
#endif
#ifndef USE_DFPLAYER
#define USE_DFPLAYER 1
#endif
#endif

// --- Pantalla TFT 4" ILI9488 + táctil XPT2046 (Binghe / genérica SPI) ---
#define TFT_MOSI_PIN  23
#define TFT_MISO_PIN  19   // T_DO táctil (SDO pantalla sin conectar)
#define TFT_SCK_PIN   18
#define TFT_CS_PIN    15
#define TFT_DC_PIN    2
#define TFT_RST_PIN   4
#define TFT_BL_PIN    -1   // -1 = backlight a 3.3V fijo
#define TOUCH_CS_PIN  12
#define TOUCH_IRQ_PIN 255  // 21 si cableas T_IRQ; 255 = sin IRQ

// --- Lector RFID RC522 (Binghe 13,56 MHz) — SPI compartido ---
#define RFID_SS_PIN   5    // SDA / NSS
#define RFID_RST_PIN  22

// --- Audio juego Tarjetas (animales) ---
// (USE_DFPLAYER lo define TFG_MODO_PRUEBA arriba)
#define SPEAKER_PIN       21  // Fallback buzzer si USE_DFPLAYER=0
#define DFPLAYER_RX_PIN   16  // ESP32 RX2 <- DFPlayer TX
#define DFPLAYER_TX_PIN   17  // ESP32 TX2 -> DFPlayer RX (1kΩ recomendado)

// Nombres Simón
static const char *COLOR_NAMES[] = {"Rojo", "Verde", "Azul", "Amarillo", "Blanco"};
static const int COLOR_GPIO[] = {32, 33, 25, 26, 27};

// Fallos seguidos para parar partida (Simón y Tarjetas)
static const int MAX_CONSECUTIVE_FAILS = 3;
