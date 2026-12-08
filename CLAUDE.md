# CLAUDE.md — contexto para sesiones de desarrollo

Proyecto: **KB MUSIQUERO PLAYER — Versión Pedro — By Castro Labs**. Android (Kotlin + Compose + Media3). minSdk 29, target/compile 35.
Paquete: `com.castrolabs.kbmusiquero`. Repositorio **público**: nunca versionar la fotografía personal de Pedro
(usar `-PkbPrivatePhoto=/ruta` solo para capturas locales; el resultado queda fuera del repo).

## Antes de trabajar
1. Leer `PROGRESS.md` (último checkpoint) y `FEATURE_MATRIX.md` (estado real).
2. SDK: `ANDROID_HOME=/opt/android-sdk` (instalar cmdline-tools + `platforms;android-35` + `build-tools;35.0.0` si falta).
3. Verificación mínima antes de commitear: `./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease`.
4. Capturas: `./gradlew recordPaparazziDebug` (actualiza `app/src/test/snapshots/images`).

## Reglas del producto (resumen del prompt maestro)
- Nada simulado: EQ = DSP real (`audio/Equalizer10Band`), visualizadores = PCM real (`audio/AudioTap` → `SpectrumAnalyzer`).
- No inventar datos técnicos: si `Format` no trae bitrate/kHz se muestra "—".
- No declarar formatos/funciones como probados sin evidencia; actualizar `FEATURE_MATRIX.md`.
- Sin anuncios, cuentas, analítica, permisos innecesarios ni SMB1. Sin crossfade, ReplayGain, reverb ni grabación de radio.
  (El temporizador de apagado se agregó en v0.3.0 por pedido del propietario.)
- Radio: solo HTTPS, nunca habilitar texto claro global ni desactivar TLS; no inventar resultados de emisoras
  (validar con `tools/validate_radios.py`); un único ExoPlayer para música y radio.
- "By Castro Labs" siempre visible en el reproductor (`ui/components/PlayerParts.kt` → `Signature`).
- No publicar en Google Play ni subir secretos.

## Mapa rápido
- `playback/PlaybackService.kt` — ExoPlayer + MediaSession (única fuente de verdad); renderers con `EqAudioProcessor` + `TapAudioProcessor`.
- `playback/PlayerConnection.kt` — MediaController → `StateFlow<PlayerUi>`.
- `ui/MainViewModel.kt` — estado de UI, persistencia (DataStore), foto, skins.
- `ui/PlayerScreen.kt` — layouts vertical/horizontal/compacto/automóvil (composables sin estado vía `PlayerCallbacks`).
- `theme/` — 20 `ThemeSpec` + texturas procedurales; `skin/` — temas mezclados y `.kbskin`.
- `viz/Visualizers.kt` — 20 visualizadores.
- `radio/` — lógica de radio; `playback/RadioEngine.kt` — radio dentro del servicio; `ui/radio/` — pantallas de radio.
  Ver `RADIO_ARCHITECTURE.md`.
