# KB MUSIQUERO PLAYER — Versión Pedro
**By Castro Labs**

Reproductor musical para Android 10+ (API 29) inspirado funcionalmente en los reproductores clásicos de escritorio
(transporte directo, ecualizador gráfico, playlist, visualizadores, skins), con identidad visual 100 % original:
carcasa tridimensional, estética urbana/grafiti, 20 temas y 20 visualizadores reactivos al audio real.

Gratis · sin publicidad · sin cuentas · sin rastreadores · reproducción local 100 % offline.

**Nuevo en 0.3.0: modo RADIO** integrado (selector PLAYER / RADIO en la cabecera). La música sigue funcionando sin
conexión; **la radio necesita Internet** y usa datos. Las emisoras pueden emitir su propia publicidad (la app no
agrega ninguna). Ver [RADIO_ARCHITECTURE](RADIO_ARCHITECTURE.md) · [RADIO_STATIONS](RADIO_STATIONS.md) ·
[RADIO_VALIDATION_REPORT](RADIO_VALIDATION_REPORT.md).

| Radio Vintage | Radio Digital | Memorias y favoritas |
|---|---|---|
| ![](app/src/test/snapshots/images/com.castrolabs.kbmusiquero.screenshots_RadioScreenshotTest_radio_vintage.png) | ![](app/src/test/snapshots/images/com.castrolabs.kbmusiquero.screenshots_RadioScreenshotTest_radio_digital.png) | ![](app/src/test/snapshots/images/com.castrolabs.kbmusiquero.screenshots_RadioScreenshotTest_library_memories.png) |

| Yellow Urban (Versión Pedro) | Cyber Night | Comic Beats |
|---|---|---|
| ![](app/src/test/snapshots/images/com.castrolabs.kbmusiquero.screenshots_ScreenshotTest_player_yellowUrban.png) | ![](app/src/test/snapshots/images/com.castrolabs.kbmusiquero.screenshots_ScreenshotTest_player_cyberNight.png) | ![](app/src/test/snapshots/images/com.castrolabs.kbmusiquero.screenshots_ScreenshotTest_player_comicBeats.png) |

| 20 temas | 20 visualizadores (análisis FFT real de señal sintética) |
|---|---|
| ![](app/src/test/snapshots/images/com.castrolabs.kbmusiquero.screenshots_ScreenshotTest_themes_all20.png) | ![](app/src/test/snapshots/images/com.castrolabs.kbmusiquero.screenshots_ScreenshotTest_visualizers_all20.png) |

![Tablet / horizontal](app/src/test/snapshots/images/com.castrolabs.kbmusiquero.screenshots_ScreenshotTest_player_landscape.png)

> Las capturas son renderizados reales de los composables de producción (Paparazzi/layoutlib, ver `ScreenshotTest`).
> Los datos de pista son de ejemplo porque la JVM no reproduce audio. La fotografía personal de Pedro **no** está en
> este repositorio público: se carga desde la app (Configuración → Fotografía).

## Estado
Ver **[FEATURE_MATRIX.md](FEATURE_MATRIX.md)** (estado real de cada función) y **[PROGRESS.md](PROGRESS.md)**.
En resumen, esta primera entrega implementa el núcleo: motor Media3 en segundo plano, EQ DSP real de 10 bandas
+ 20 presets, 20 visualizadores alimentados por PCM real, 20 temas, editor de skins con formato `.kbskin`,
fotografía con 10 filtros locales, nombre de edición editable, biblioteca MediaStore, cola persistente y 3 idiomas.
Quedan pendientes (documentado): SMB/red, letras/karaoke, widgets, Android Auto, Chromecast,
editor de etiquetas, duplicados, estadísticas, playlists inteligentes/M3U y copias de seguridad.

## Compilar
Ver [BUILD_INSTRUCTIONS.md](BUILD_INSTRUCTIONS.md). Rápido:
```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```
El APK de desarrollo queda en `app/build/outputs/apk/debug/`. GitHub Actions lo publica como artefacto en cada push.

## Documentación
[ARCHITECTURE](ARCHITECTURE.md) · [DESIGN_SYSTEM](DESIGN_SYSTEM.md) · [ROADMAP](ROADMAP.md) · [TEST_REPORT](TEST_REPORT.md) ·
[SECURITY](SECURITY.md) · [PRIVACY_POLICY](PRIVACY_POLICY.md) · [THIRD_PARTY_LICENSES](THIRD_PARTY_LICENSES.md) ·
[RELEASE_CHECKLIST](RELEASE_CHECKLIST.md) · [CHANGELOG](CHANGELOG.md) · [MANUAL_USUARIO](MANUAL_USUARIO.md)
