# Mapa del proyecto — TFG Juegos Interactivos

Guía rápida para encontrar código. Abre esta carpeta en Android Studio con **MyApplication** como raíz del proyecto.

## Raíz del repositorio

```
TFG-App-Interactiva/
└── MyApplication/          ← Proyecto Android (abrir este en Android Studio)
    ├── app/                ← App móvil
    ├── backend/            ← Servidor Flask (sync de datos)
    ├── firmware/           ← Código ESP32 (Simón + Tarjetas)
    └── CODIGO.md           ← Este archivo
```

## App Android (`app/`)

### Punto de entrada
| Archivo | Qué hace |
|---------|----------|
| `MainActivity.kt` | Arranca la app Compose |
| `ui/SimonApp.kt` | Navegación entre pantallas |
| `ui/navigation/Routes.kt` | Rutas (login, home, admin…) |

### Pantallas (`ui/`)
| Carpeta | Contenido |
|---------|-----------|
| `auth/` | Login y registro (`LoginScreen`, `RegisterScreen`, `AuthViewModel`) |
| `home/` | Pantalla del jugador (`UserHomeScreen`, `UserHomeViewModel`) |
| `admin/` | Panel admin, detalle usuario, export/import |
| `theme/` | Colores, tipografía, animaciones globales |
| `util/GameFormatters.kt` | Textos de partidas, gráficos, paquetes Bluetooth |

### Componentes reutilizables (`ui/components/`)
| Archivo | Contenido |
|---------|-----------|
| `GameAnimations.kt` | Pad Simón, tarjeta animada de animales, puntos de color |
| `AppLayout.kt` | Fondo, barra superior, menú, filas del historial |
| `UiWidgets.kt` | Tarjetas, botones, estadísticas, estado Bluetooth |
| `Charts.kt` | Gráficos de barras y anillo de precisión |

### Datos y lógica (`data/`, `auth/`, `bluetooth/`, `network/`, `export/`)
| Carpeta | Contenido |
|---------|-----------|
| `data/` | Room (usuarios, partidas), estadísticas, seed demo |
| `auth/SessionManager` | Sesión login / rol admin |
| `bluetooth/BLuetoothManager` | Conexión ESP32 y parseo S,... / T,... |
| `network/SyncWorker` | Sincronización con backend Flask |
| `export/` | Exportar/importar CSV y PDF (admin) |

### Recursos (`app/src/main/res/`)
| Carpeta | Contenido |
|---------|-----------|
| `values/strings.xml` | Textos (nombre app, login, admin…) |
| `values/colors.xml` | Paleta Simón + tema oscuro |
| `drawable/` | Iconos launcher, menú, imágenes de animales (Tarjetas) |

## Opciones avanzadas (solo usuario)

En la pantalla principal del jugador, al final del scroll: **Opciones avanzadas**.

Son herramientas de **prueba y desarrollo**, no necesarias en uso normal:

1. **URL sync** — Dirección del servidor Flask para subir partidas.
2. **Guardar URL Sync** — Guarda esa URL en el móvil.
3. **Prueba manual S,... / T,...** — Simula una partida sin ESP32 (pegar paquete Bluetooth).
4. **Guardar paquete manual** — Graba esa partida en la base de datos local.
5. **Forzar sincronización** — Envía datos al servidor ya, sin esperar al ciclo automático (cada 15 min).

La conexión Bluetooth normal está **fuera** de este bloque (sección “Conexión” + menú ☰).

## Firmware (`firmware/`)
| Carpeta | Juego |
|---------|-------|
| `tfg_sistema/` | Sistema completo TFT + RFID + Simón + Tarjetas |
| `simon_dice/` | Prototipo Simón |
| `rfid_test/` | Prueba lector RFID |

## Backend (`backend/`)
| Archivo | Qué hace |
|---------|----------|
| `server.py` | API REST para recibir partidas |
| `requirements.txt` | Dependencias Python |

---

**Nombre en el móvil:** `TFG Juegos Interactivos` (`strings.xml` → `app_name`).
