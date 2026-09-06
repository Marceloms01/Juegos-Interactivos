# Sistema TFG — ESP32 + TFT + RFID + Simón Dice

Proyecto unificado: **Simón Dice** + **tarjetas RFID** + feedback **verde/rojo** en pantalla TFT.
Dos botones físicos de inicio (sin menú táctil).

> La TFT 4" ILI9488 es el módulo SPI. El táctil **no se usa** en este montaje.

---

## 0. Modo completo

En `config_pins.h`:

```cpp
#define TFG_MODO_PRUEBA 0
```

Guía rápida de todo el cableado: **`CABLEADO_COMPLETO.md`**.

---


| GPIO | Uso |
|------|-----|
| **2** | TFT DC |
| **4** | TFT RST |
| **5** | RFID SS (SDA) |
| **13** | **Botón INICIO Tarjetas** |
| **14** | **Botón INICIO Simón Dice** |
| **15** | TFT CS |
| **16** | DFPlayer TX → RX2 |
| **17** | DFPlayer RX ← TX2 |
| **18** | SPI SCK (TFT + RFID) |
| **19** | SPI MISO (RFID; **SDO pantalla sin cablear**) |
| **22** | RFID RST |
| **23** | SPI MOSI |
| **25,26,27,32,33** | Simón (LED+botón por color) |
| **3.3V** | TFT, RFID, backlight |
| **5V** | DFPlayer |
| **GND** | Común |

**Sin táctil:** no cablees T_CS / T_DO / T_DIN / T_IRQ. La TFT solo muestra **verde** (acierto) o **rojo** (fallo).

### Botones de inicio

```
GPIO 14 ----[ botón Simón ]---- GND
GPIO 13 ----[ botón Tarjetas ]---- GND
```

Sin resistencia (pull-up interno). Durante Tarjetas, pulsar otra vez GPIO 13 **repite el sonido**. El otro botón (el del juego que no está activo) **vuelve a la espera**.

---

## 2. Pantalla TFT 4" ILI9488 + táctil (Binghe / genérica)

Etiquetas habituales en el flex de la pantalla:

| Pin pantalla | → ESP32 | Notas |
|--------------|---------|-------|
| **VCC** | 3.3V | Si tu módulo trae regulador y jumper **J1**: con ESP32 suele ir **J1 cerrado** (puente 3,3 V). Si alimentas a 5 V, J1 abierto. |
| **GND** | GND | |
| **CS** | GPIO **15** | Chip select display |
| **RESET** / **RST** | GPIO **4** | |
| **DC** / **RS** | GPIO **2** | |
| **SDI** / **MOSI** | GPIO **23** | |
| **SCK** | GPIO **18** | |
| **LED** / **BLK** | 3.3V | Retroiluminación siempre encendida (o GPIO PWM) |
| **SDO** / **MISO** | **NO conectar** | ILI9488 a veces bloquea el bus SPI |
| **T_CS / T_CLK / T_DIN / T_DO / T_IRQ** | **NO conectar** | Táctil desactivado (`USE_TOUCH 0`) |

**Sin bolígrafo táctil:** la pantalla solo se usa para feedback verde/rojo.

---

## 3. Lector RFID RC522 ([Binghe B0D622MFK1](https://www.amazon.es/dp/B0D622MFK1))

| Pin RC522 | → ESP32 |
|-----------|---------|
| **3.3V** | 3.3V (**nunca 5 V**) |
| **GND** | GND |
| **RST** | GPIO **22** |
| **SDA** / **SS** | GPIO **5** |
| **SCK** | GPIO **18** |
| **MOSI** | GPIO **23** |
| **MISO** | GPIO **19** |
| **IRQ** | sin conectar |

Tarjetas **13,56 MHz MIFARE** (S50) incluidas en el kit.

---

## 4b. Audio — sonidos reales de animales (DFPlayer Mini)

El juego **Tarjetas** usa **5 MP3** (Perro, Vaca, Rana, Gallo, Gato).

Los archivos están en `firmware/tfg_sistema/sounds/`:

| microSD | Animal | Origen |
|---------|--------|--------|
| `001.mp3` | Perro | dog bark |
| `002.mp3` | Vaca | cow moo |
| `003.mp3` | Rana | frog croak |
| `004.mp3` | Gallo | rooster |
| `005.mp3` | Gato | cat meow |

### Cableado DFPlayer Mini

| DFPlayer | → ESP32 / altavoz |
|----------|-------------------|
| **VCC** | **5V** (preferible; algunos aceptan 3.3V) |
| **GND** | GND |
| **TX** | GPIO **16** (RX2 del ESP32) |
| **RX** | GPIO **17** (TX2) — pon **1 kΩ** en serie |
| **SPK_1 / SPK_2** | Altavoz 8 Ω (no uses GPIO 13 con DFPlayer) |

1. Formatea la microSD (FAT32).
2. Copia en la **raíz** `001.mp3` … `005.mp3` (carpeta `sounds/` del proyecto).
3. Inserta la SD en el DFPlayer y alimenta.

Si el DFPlayer no está conectado, el firmware usa **tonos de respaldo** en GPIO **21** (buzzer).

### Opción buzzer (solo pruebas, sin MP3)

```
GPIO 21 ----[opcional 100Ω]---- (+) buzzer (-) ---- GND
```

> GPIO **13** está reservado para el **botón INICIO Tarjetas**.
---

## 5. Simón Dice (igual que antes)

| Color | GPIO | LED | Botón |
|-------|------|-----|-------|
| 0 Rojo | 32 | 220 Ω | a GND |
| 1 Verde | 33 | 220 Ω | a GND |
| 2 Azul | 25 | **470 Ω** | a GND |
| 3 Amarillo | 26 | 220 Ω | a GND |
| 4 Blanco | 27 | 470 Ω | a GND |
| INICIO Simón | **14** | — | Sí → GND |
| INICIO Tarjetas | **13** | — | Sí → GND |

---

## 5. Esquema general

```
                    ESP32
                      |
     +----------------+----------------+----------------+
     |                |                |                |
   TFT 4"          RC522           Simon LEDs     Botones inicio
  ILI9488          RFID             + botones     GPIO14 / GPIO13
  (solo color)
```

**SPI compartido:** TFT y RFID usan **18, 19, 23**. CS propios: TFT=15, RFID=5.

---

## 6. Arduino IDE — librerías

1. **TFT_eSPI** (Bodmer)
2. **MFRC522** (GithubCommunity / miguelbalboa)

> Librería táctil **no necesaria** (`USE_TOUCH 0`).

### Configurar TFT_eSPI (importante)

1. Copia `Setup_TFG_ILI9488.h` a:
   ```
   Documentos/Arduino/libraries/TFT_eSPI/User_Setups/
   ```
2. Abre `TFT_eSPI/User_Setup_Select.h`
3. Comenta otros `#include` de setups y añade:
   ```cpp
   #include <User_Setups/Setup_TFG_ILI9488.h>
   ```
4. Guarda y reinicia Arduino IDE.

### Placa

- **ESP32 Dev Module**
- Monitor serie: **115200**

Abre y sube: **`tfg_sistema/tfg_sistema.ino`**

---

## 7. Uso

### Elegir juego (botones físicos)
| Botón | GPIO | Acción |
|-------|------|--------|
| **INICIO Simón** | **14** | Arranca Simón Dice |
| **INICIO Tarjetas** | **13** | Arranca juego RFID |
| El otro botón (durante un juego) | | Vuelve a la pantalla de espera |

### Simón Dice
1. Pulsa **GPIO 14**.
2. **Verde** en pantalla = nivel superado.
3. **Rojo** = fallo, vuelta a nivel 1.
4. Al completar nivel 4: todos los LEDs + pantalla verde + datos Bluetooth.
5. Al acabar (victoria o 3 fallos seguidos) vuelve a la espera.

### Tarjetas RFID — cómo funciona (TFG)

1. Pulsa **GPIO 13** (INICIO Tarjetas).
2. **Primera vez:** la pantalla pide registrar las 5 tarjetas (Perro → Vaca → Rana → Gallo → Gato). Acerca una distinta por animal. **No hace falta** el monitor serie.
3. Luego empieza el juego: **5 niveles** (orden aleatorio).
4. En cada nivel la pantalla muestra:
   - Nivel X / 5  
   - Qué animal suena  
   - “Reproduciendo…” / “Pasa la tarjeta”  
   - Aciertos y fallos  
5. Verde = acierto · Rojo = fallo. GPIO **13** otra vez = repetir sonido.
6. Al completar 5 aciertos o 3 fallos seguidos → Bluetooth `T,...` y vuelve a la espera.

### Comandos serie (opcionales)
| Tecla | Acción |
|-------|--------|
| **L** | Forzar registro RFID en pantalla |
| **S** | Iniciar Simón |
| **T** | Iniciar Tarjetas |

---

## 8. Pantalla roja / verde

| Evento | Pantalla |
|--------|----------|
| Nivel Simón completado | Verde + "Nivel X OK" |
| Fallo Simón | Rojo + "Vuelta al nivel 1" |
| Simón terminado (4 niveles) | Verde + "¡Todos los niveles!" |
| Tarjeta RFID correcta | Verde + nombre animal |
| Tarjeta RFID incorrecta | Rojo + animal que sonaba |

---

## 9. Bluetooth

Nombre: **`ESP32_Simon_TFG`**

| Juego | Cuándo envía | Formato |
|-------|----------------|---------|
| Simón | Fin de partida (4 niveles o 3 fallos) | `S,duracion,aciertos,fallos,nivel,completado,esperado,pulsado` |
| Tarjetas | Fin de partida (5 aciertos o 3 fallos) | `T,duracion,aciertos,fallos,intentos,completado` |

---

## 10. Si algo no funciona

| Problema | Solución |
|----------|----------|
| Pantalla blanca | Revisa DC=2, CS=15, RST=4, MOSI=23, SCK=18; configura TFT_eSPI |
| Botón inicio no responde | Comprueba GPIO 14/13 a GND (patas diagonales del pulsador) |
| RFID no lee | Solo **3.3V**; SS=5, RST=22; tarjeta a <3 cm |
| LED azul siempre on | Resistencia 470–680 Ω + sube sketch Simón actualizado |
| Conflicto SPI | SDO de la **pantalla** sin cablear; MISO solo desde **T_DO** y RFID |

---

## Carpetas

| Carpeta | Contenido |
|---------|-----------|
| `firmware/simon_dice/` | Solo Simón (sin pantalla/RFID) |
| `firmware/tfg_sistema/` | **Sistema completo TFG** ← usa este |
