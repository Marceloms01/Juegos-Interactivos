# TFG - Juegos Interactivos (código esencial)

Copia reducida del código del TFG para subida a GitHub.

## Qué incluye

- **App Android** (módulo `app`): Gradle raíz/wrapper, `app/build.gradle.kts`, ProGuard y todo el árbol `app/src/main`.
- **Firmware ESP32** (`firmware/tfg_sistema`): sketch `.ino` y cabeceras `.h` del sistema.

## Qué se excluye

- Carpetas de **build** / artefactos generados
- Documentación **LaTeX** y materiales auxiliares
- Sonidos **mp3** del firmware
- Tests auxiliares y código de soporte no esencial
- Backend / base de datos

## Repositorio oficial

https://github.com/Marceloms01/Juegos-Interactivos.git

## Cómo abrir

1. **Android Studio**: File → Open y selecciona esta carpeta (raíz con `settings.gradle.kts`).
2. **Arduino IDE**: abre `firmware/tfg_sistema/tfg_sistema.ino` (placa ESP32).
