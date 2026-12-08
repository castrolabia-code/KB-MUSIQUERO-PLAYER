# Licencias de terceros

| Componente | Versión | Licencia |
|---|---|---|
| AndroidX (core, appcompat, activity, lifecycle, datastore) | ver `gradle/libs.versions.toml` | Apache 2.0 |
| Jetpack Compose (BOM 2024.12.01), Material 3, material-icons-extended | — | Apache 2.0 |
| AndroidX Media3 (exoplayer, hls, session, common) | 1.5.1 | Apache 2.0 |
| Kotlin stdlib, kotlinx-coroutines | 2.1.0 / 1.9.0 | Apache 2.0 |
| Guava (transitiva de Media3) | — | Apache 2.0 |
| Paparazzi (solo pruebas) | 1.3.5 | Apache 2.0 |
| JUnit (solo pruebas) | 4.13.2 | EPL 1.0 |
| org.json (solo pruebas JVM) | 20240303 | Public Domain |

## Tipografías (incluidas en `app/src/main/res/font`, textos de licencia en `third_party/fonts/`)
| Fuente | Autor | Licencia |
|---|---|---|
| Bungee | David Jonathan Ross | SIL OFL 1.1 |
| Permanent Marker | Font Diner | Apache 2.0 |
| Share Tech Mono | Carrois Type Design | SIL OFL 1.1 |
| Bangers | Vernon Adams | SIL OFL 1.1 |
| Pacifico | Vernon Adams et al. | SIL OFL 1.1 |
| Orbitron | Matt McInerney | SIL OFL 1.1 |
| Anton | Vernon Adams / The Anton Project Authors | SIL OFL 1.1 |
| Montserrat | Julieta Ulanovsky et al. | SIL OFL 1.1 |
| Sedgwick Ave Display | Kevin Burke / The Sedgwick Ave Project Authors | SIL OFL 1.1 |
| Passion One (Black) | Fontstage | SIL OFL 1.1 |

## Recursos gráficos
Logotipo, icono, texturas de materiales, botones y visualizadores: originales de Castro Labs, generados por
código (vectores y Canvas). No se usan recursos, logotipos ni código de Winamp.

## Datos de radio
- **Radio Browser** (https://www.radio-browser.info): directorio comunitario de emisoras, de uso libre y
  gratuito según el propio proyecto (revisar sus condiciones antes de una distribución pública). Se consulta en tiempo de ejecución; no se incluye ninguna copia en el APK.
- Catálogo de fábrica: nombres, frecuencias y URLs públicas de 20 emisoras argentinas, usados solo para sintonizarlas.
  No se incluyen logotipos ni marcas gráficas de las emisoras (la app dibuja insignias con iniciales). Cada emisora
  es titular de sus contenidos y puede emitir su propia publicidad.
- `tools/validate_radios.py` usa `requests` (Apache 2.0) y FFmpeg (LGPL/GPL) **solo como herramientas externas de
  desarrollo**; no se distribuyen con la app.
