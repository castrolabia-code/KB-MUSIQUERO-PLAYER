# Informe de pruebas — 2026-12-08

## v0.3.0 (RADIO) — corrida actual
`./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease` → **BUILD SUCCESSFUL**.
- **105 pruebas, 0 fallos**: AudioDspTest 15 · SkinSecurityTest 15 · MiscTest 8 · PlaylistTest 6 ·
  **RadioLogicTest 22** · **StreamResolverTest 12** · ScreenshotTest 12 · **RadioScreenshotTest 15**.
- `lintDebug`: 0 errores (86 avisos: versiones de dependencias, recursos sin usar, etc.).
- APK release sin firmar: 6,4 MB (R8).

### Deterministas (sin Internet)
| Suite | Qué demuestra |
|---|---|
| RadioLogicTest (22) | catálogo de 20 emisoras válido con memorias 1–20; instalación nueva; actualización del catálogo que no resucita borradas, no pisa personalizadas, no duplica por URL con parámetros de sesión y conserva memorias; borrar limpia memorias/favoritas/recientes; memorias asignar/mover/vaciar; favoritas orden/grupos; recientes con tope; dial que solo recorre emisoras reales y da la vuelta; frecuencia repetida; JSON ida y vuelta y JSON dañado/IDs inválidos; seguridad de URL (http, file, javascript, content, rtsp, credenciales, largo, loopback solo en pruebas); redacción de tokens; HLS vs lista M3U vs PLS vs HTML; firmas de audio; ICY; backoff 1-2-4-8-16-30-30 s; estimación MB/h; fixture de Radio Browser (HTTPS, frecuencia por nombre, UUID, servidores válidos); importación M3U/PLS con duplicados y rechazos; copia JSON ida y vuelta |
| StreamResolverTest (12) | servidor HTTP local controlado (127.0.0.1): audio con cabeceras ICY y User-Agent, firma sin Content-Type, cadena de redirecciones, bucle de redirecciones limitado, lista M3U con entrada caída, PLS, manifiesto HLS no tratado como lista, página HTML, 404, lista vacía, rechazo de http y file sin conectar, timeout de lectura, cancelación, host inexistente |
| RadioScreenshotTest (15) | Vintage (nogal, tema), Digital (tema, acero), errores (reconectando / HTTP 404), horizontal, tablet horizontal y vertical, biblioteca (todas, memorias, favoritas), búsqueda, alta de emisora, ajustes de radio, selector en 4 temas. Datos de estado fijados a mano (en JVM no hay red ni audio) |

Las capturas del reproductor (`ScreenshotTest`) se regrabaron: la única diferencia es el selector PLAYER/RADIO en la
cabecera (comparadas píxel a píxel contra la versión anterior; el resto queda igual salvo un desplazamiento de ~1 px).

### Externas (Internet real) — separadas
`tools/validate_radios.py` → RADIO_VALIDATION_REPORT.md: 8/20 con audio decodificado; 12 sin verificar desde el
entorno (proxy). No forman parte de `testDebugUnitTest` para que el CI no dependa de emisoras de terceros.

### No realizadas (requieren teléfono) — NO aprobadas
Reproducción de radio en el teléfono, cambio de modo audible sin superposición, notificación/Bluetooth/auriculares en
modo radio, cambio Wi-Fi ↔ datos, consumo medido, temporizador, PROBAR RADIO, SAF de importación/exportación,
háptica/clic del selector, TalkBack, batería.

---
## Corridas anteriores

Entorno: contenedor Linux cloud, JDK 21 (target 17), Android SDK 35, **sin emulador (sin KVM)**.

## Automáticas (JVM)
`./gradlew testDebugUnitTest` → **35 pruebas, 0 fallos** + 10 capturas renderizadas.

| Suite | Pruebas | Qué demuestra |
|---|---|---|
| AudioDspTest (14) | biquad, EQ plano transparente, corte −12 dB a 1 kHz medido sobre seno real (±0,6 dB) sin afectar 62 Hz, realce relativo +12 dB con pre-atenuación, cada una de las 10 bandas, graves/agudos, limitador, realce extremo sin clipping, FFT (bin correcto para 1 kHz), analizador (banda de 2 kHz, RMS de 0,5/√2, silencio = 0, separación estéreo, ruido de banda ancha), 20 presets válidos | El EQ y el análisis son reales y medibles |
| SkinSecurityTest (14) | round-trip, foto opcional, zip-slip, subdirectorios, `.dex`, sin manifiesto, versión futura, componente desconocido, id inválido, imagen falsa, basura, duplicado por mayúsculas, zip-bomb (5 MiB → <100 KB), demasiadas entradas, lista con ítems inválidos | Importación de `.kbskin` defensiva |
| MiscTest (6) | formato de tiempo, 20 temas con 20 texturas distintas, 20 visualizadores, filtro/orden de biblioteca, búsqueda en 25 000 pistas < 2 s, 10 filtros de foto | Catálogos completos y rendimiento de búsqueda |
| ScreenshotTest (10) | Reproductor en 6 temas, horizontal/tablet, compacto, grilla de 20 temas, 20 visualizadores con análisis real de señal sintética | Render real de los composables de producción |

## Estáticas
`./gradlew lintDebug` → 0 errores. Avisos: dependencias con versiones más nuevas (decisión documentada), recursos de texto sin usar.

## Compilación
assembleDebug ✅ · assembleRelease ✅ (R8, 5,4 MB, sin firmar) · bundleRelease ✅ (6,5 MB, sin firma de distribución).

## No realizadas (requieren hardware) — NO aprobadas
Reproducción real de cada formato, audibilidad del EQ en dispositivo, sincronía del visualizador, notificación y
pantalla bloqueada, Bluetooth, USB Audio, auriculares, llamadas, fabricantes con ahorro agresivo, FPS reales,
consumo de batería, TalkBack, Photo Picker en Android 10. Ver `RELEASE_CHECKLIST.md`.
