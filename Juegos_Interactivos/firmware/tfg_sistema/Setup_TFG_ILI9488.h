// Copia este archivo a:
//   Arduino/libraries/TFT_eSPI/User_Setups/Setup_TFG_ILI9488.h
// y en User_Setup_Select.h:
//   #include <User_Setups/Setup_TFG_ILI9488.h>

#define USER_SETUP_ID 999

#define ILI9488_DRIVER

// Orden RGB/BGR lo fuerza display_ui.h tras setRotation (MADCTL)
#define TFT_WIDTH  480
#define TFT_HEIGHT 320

#define TFT_MISO -1  // SDO de la TFT sin cable
#define TFT_MOSI 23
#define TFT_SCLK 18
#define TFT_CS   15
#define TFT_DC    2
#define TFT_RST   4

#define LOAD_GLCD
#define LOAD_FONT2
#define LOAD_FONT4
#define LOAD_FONT6
#define LOAD_FONT7
#define LOAD_FONT8
#define LOAD_GFXFF
#define SMOOTH_FONT

#define SPI_FREQUENCY       10000000
#define SPI_READ_FREQUENCY   5000000
#define SPI_TOUCH_FREQUENCY  2500000
