# Arquitectura

## Decisiones
| Tema | Decisión | Justificación |
|---|---|---|
| Módulos | Un módulo `app` con paquetes por responsabilidad | El prompt permite ajustar para evitar sobreingeniería. Los paquetes replican los módulos sugeridos (`audio`≈core-audio, `playback`≈feature-player, `theme`/`skin`≈feature-themes, `viz`, `photo`, `library`, `data`). Se dividirá en módulos Gradle cuando entren red/SMB, Room y Auto. |
| DI | Contenedor manual (`KbApp`) | Hilt agrega kapt/ksp y tiempo de compilación sin beneficio con el tamaño actual. |
| Navegación | Estado `Screen` + `BackHandler` | 5 pantallas planas; Navigation Compose se incorporará con pantallas anidadas. |
| Persistencia | DataStore Preferences | Configuración, EQ, favoritos, temas personalizados y cola. Room queda para la biblioteca indexada (fase 3b). |
| Reproducción | Media3 1.5.1: `ExoPlayer` dentro de `MediaSessionService` | Notificación, pantalla bloqueada, auriculares, Bluetooth, audio focus y "becoming noisy" provistos por Media3. |
| Toolchain | AGP 8.7.3 · Kotlin 2.1.0 · Compose BOM 2024.12.01 · Gradle 8.14.3 · JDK 17 | Combinación estable y verificada en este entorno. Lint informa versiones más nuevas: actualizar en bloque y re-verificar (ROADMAP). |

## Flujo de audio
```
Archivo/stream → Extractor → Decoder (MediaCodec) → PCM 16-bit
   → EqAudioProcessor (10 peaking + low/high shelf + pre-atenuación + limitador suave)
   → TapAudioProcessor (copia PCM a AudioTap, passthrough, sin bloqueo)
   → Sonic (velocidad 0.5–2.0x, conserva tono) → AudioTrack
```
- `EqSettings` (volátil) es escrito por la UI y leído por el hilo de audio: cambios audibles en tiempo real.
- Formatos no PCM16/float (passthrough/offload) desactivan el EQ y la UI lo informa (`activeOnCurrentFormat`).
- `AudioTap` es un buffer circular de 32768 frames. El visualizador lee la ventana correspondiente a la posición
  audible estimada (`escritos + tiempo transcurrido − latencia`), latencia configurable ("Sincronía visual").

## Estado de reproducción
`PlaybackService` es la **única** fuente de verdad. La UI usa `MediaController` (`PlayerConnection`) y expone
`StateFlow<PlayerUi>`. La cola, índice, posición, shuffle, repeat, velocidad y volumen se persisten (`QueueCodec`)
en eventos y cada 10 s, y se restauran preparados (sin reproducir) al iniciar el servicio.

## UI
Compose, sin imágenes estáticas de fondo con zonas táctiles: cada botón/slider/display es un composable
independiente y accesible. `PlayerCallbacks` desacopla los layouts del ViewModel (permite capturas con Paparazzi).
Texturas de materiales procedurales (Canvas) → no hay assets con licencias de terceros.

## Paquetes
- `audio/` Biquad, Equalizer10Band, EqPresets, Fft, SpectrumAnalyzer, AudioTap, procesadores Media3.
- `playback/` servicio, conexión, codec de cola.
- `data/` modelos de configuración y repositorio DataStore.
- `library/` MediaStore + búsqueda/orden puros.
- `photo/` almacenamiento privado acotado y 10 filtros.
- `theme/` especificación de temas, 20 temas, texturas, fuentes, resolución de temas mezclados.
- `skin/` CustomTheme y formato `.kbskin` validado.
- `viz/` 20 visualizadores.
- `radio/` lógica de radio pura (emisora, biblioteca, seguridad de URL, detección de streams, Radio Browser, E/S).
- `ui/` pantallas y componentes; `ui/radio/` receptor, biblioteca, búsqueda y ajustes de radio.

## Radio
Ver [RADIO_ARCHITECTURE.md](RADIO_ARCHITECTURE.md): un único ExoPlayer para música y radio, `RadioEngine` dentro del
servicio, `ModeAwarePlayer` para los controles del sistema y `EngineBus` para el estado.
