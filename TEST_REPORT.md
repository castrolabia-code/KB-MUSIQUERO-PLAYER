# Informe de pruebas — 2026-12-08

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
