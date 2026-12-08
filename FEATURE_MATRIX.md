# Matriz de funcionalidades

Estados: **Pendiente** · **En desarrollo** · **Implementada** (compila, sin prueba automática del comportamiento) ·
**Probada automáticamente** · **Probada físicamente** · **Bloqueada** · **Incompatible** · **Requiere autorización externa**.

> Ninguna función está marcada "Probada físicamente": no hubo dispositivo ni emulador (sin KVM en el entorno cloud).
> Ver `RELEASE_CHECKLIST.md` → lista de pruebas físicas pendientes.

| # | Funcionalidad | Estado | Archivos | Pruebas / evidencia | Limitaciones |
|---|---|---|---|---|---|
| 1 | Motor Media3/ExoPlayer en `MediaSessionService` | Implementada | playback/PlaybackService.kt | Compila; lint OK | Requiere prueba física |
| 2 | Play/Pausa/Stop/Anterior/Siguiente/Rew/FF | Implementada | playback/PlayerConnection.kt, ui/PlayerScreen.kt | Captura UI | Stop = pausa + volver a 0 (mantiene la cola) |
| 3 | Shuffle, Repeat off/lista/canción | Implementada | PlayerConnection.cycleRepeat | Captura (estado LED) | — |
| 4 | Seek por toque/arrastre; oculto en vivo | Implementada | ProgressSlider3D | Captura | — |
| 5 | Velocidad 0.5–2.0x conservando tono (Sonic) | Implementada | PlayerConnection.setSpeed | — | — |
| 6 | Volumen general | Implementada | VolumeSpeed | — | Volumen del reproductor (no del sistema); 50 % por defecto (v0.1.1) |
| 7 | Reproducción en segundo plano, notificación, pantalla bloqueada | Implementada | PlaybackService | — | Física pendiente |
| 8 | Audio focus, llamadas, desconexión de auriculares | Implementada | PlaybackService (handleAudioFocus, becomingNoisy) | — | Física pendiente |
| 9 | Persistencia/restauración de cola, posición, modos | Implementada | QueueCodec, SettingsRepository | — | URIs SAF requieren permiso persistente (se toma) |
| 10 | Abrir archivos (SAF, selección múltiple) | Implementada | KbRoot (OpenMultipleDocuments) | — | — |
| 11 | Abrir desde otras apps (ACTION_VIEW audio/*) | Implementada | MainActivity, manifest | — | — |
| 12 | Formatos MP3/AAC/M4A/FLAC/OGG/OPUS/WAV | Implementada (no verificada) | Media3 extractores por defecto | — | **No se declara compatibilidad** hasta probar con archivos reales en dispositivo |
| 13 | WMA | Pendiente | — | — | Media3 no trae decodificador WMA; requiere extensión FFmpeg (licencias LGPL/GPL a evaluar) |
| 14 | EQ real 10 bandas 31 Hz–16 kHz ±12 dB | Probada automáticamente | audio/Equalizer10Band.kt, KbAudioProcessors.kt | AudioDspTest (corte −12 dB medido a 1 kHz, aislamiento a 62 Hz, cada banda) | Se desactiva (y se informa) si la salida no es PCM16/float |
| 15 | Graves/Agudos independientes | Probada automáticamente | Equalizer10Band | AudioDspTest.bassAndTrebleShelves | — |
| 16 | Protección anti-clipping | Probada automáticamente | Equalizer10Band (pre-atenuación + limitador) | extremeBoostDoesNotClip, softClip | — |
| 17 | 20 presets + Custom | Probada automáticamente | audio/EqPresets.kt | twentyPresetsValid | — |
| 18 | Captura PCM real para visualizadores | Implementada | audio/AudioTap.kt, TapAudioProcessor | — | Sincronía estimada (latencia configurable 0–800 ms) |
| 19 | FFT, RMS, pico, ventana Hann, suavizado, estéreo | Probada automáticamente | audio/Fft.kt, SpectrumAnalyzer.kt | fftFindsSineBin, analyzerBandMatchesTone, analyzerSilenceIsZero, analyzerSeparatesStereoChannels, noise | — |
| 20 | 20 visualizadores diferenciados | Probada automáticamente (render) | viz/Visualizers.kt | Captura `visualizers_all20` con análisis real de señal sintética | Fuego/Plasma usan aleatoriedad solo para la forma; la amplitud es la señal real |
| 21 | Sin señal → visualizador en reposo + aviso | Implementada | SpectrumAnalyzer.update, VisualizerView | Captura (aviso "Sin señal") | — |
| 22 | Visualizador a pantalla completa, controles ocultables, gestos | Implementada | ui/VisualizerScreen.kt | — | — |
| 23 | Config. visualizador (colores, sensibilidad, velocidad, intensidad, suavizado, densidad, calidad) | Implementada | SettingsScreen | — | — |
| 24 | Pausa del procesamiento con pantalla apagada/no visible | Implementada | VisualizerView (repeatOnLifecycle RESUMED) | — | — |
| 25 | 20 temas completos | Probada automáticamente (render) | theme/Themes.kt, ShellTextures.kt | Captura `themes_all20`, `twentyDistinctThemes` | — |
| 26 | Editor de skins (mezcla de componentes + colores + textura) | Implementada | ui/ThemesScreen.kt, theme/ThemeResolver.kt | — | Edición fina por elemento individual (iconos, sombras) pendiente |
| 27 | Guardar/duplicar/renombrar/eliminar temas | Implementada | MainViewModel, ThemesScreen | — | — |
| 28 | Formato `.kbskin` (ZIP + manifest versionado) import/export | Probada automáticamente | skin/KbSkinFormat.kt | SkinSecurityTest (round-trip, zip-slip, zip-bomb, límites, versión, imagen falsa) | — |
| 29 | Exportar foto en `.kbskin` solo con confirmación | Implementada | ThemesScreen (diálogo) | — | — |
| 30 | Fotografía: Photo Picker (backport Android 10) | Implementada | SettingsScreen (PickVisualMedia) | — | — |
| 31 | Modos: recuadro / fondo / ambos / off / portada | Implementada | PlayerScreen | Captura (privada, no versionada) | — |
| 32 | Zoom, posición, rotación, brillo, contraste, saturación, opacidades, desenfoque | Implementada | PhotoFrame, photoColorFilter | — | Desenfoque usa `Modifier.blur` (efectivo en Android 12+; en 10–11 no se aplica) |
| 33 | 10 filtros artísticos locales | Probada automáticamente | photo/PhotoFilters.kt | allPhotoFiltersRunAndKeepSize | No es IA generativa |
| 34 | Decodificación acotada / almacenamiento privado | Implementada | photo/PhotoStore.kt | — | — |
| 35 | Nombre de edición editable (fuente, tamaño, color, alineación, posición, sombra, contorno, multicolor) | Implementada | EditionLabel, SettingsScreen | Captura | — |
| 36 | Firma "By Castro Labs" fija | Implementada | Signature | Capturas | No se puede ocultar desde la app |
| 37 | Título grafiti "KB MUSIQUERO PLAYER" + ícono con etiqueta "MUSIQUERO" | Implementada | GraffitiLogo, GraffitiWord, AndroidManifest (launcher_name) | Captura logos_all20 (20 temas); colores automáticos probados por MiscTest | Legibilidad en pantalla real pendiente |
| 37b | Velo fotográfico (foto como transparencia sobre toda la app) | Implementada | PhotoVeil, KbRoot | Captura privada local | Visibilidad real en teléfono pendiente |
| 38 | Splash de encendido (desactivable, respeta reducción de movimiento) | Implementada | KbRoot.Splash | — | — |
| 39 | Biblioteca MediaStore (canciones/artistas/álbumes/géneros/años/carpetas/favoritos/recientes) | Implementada | library/LibraryRepository.kt, LibraryScreen | libraryFilterAndSort, libraryScales25k (búsqueda < 2 s en 25k) | Sin índice Room propio aún; carga en memoria proyección mínima |
| 40 | Búsqueda y orden asc/desc | Probada automáticamente | LibraryQuery | MiscTest | — |
| 41 | Cola avanzada: reproducir ahora/siguiente/al final, mover, quitar, vaciar, saltar | Implementada | PlayerConnection, QueuePanel | — | Arrastrar y soltar pendiente (hay subir/bajar) |
| 42 | Radio por URL manual (HTTPS) | Implementada | MainViewModel.openUrl, StationEditor | UrlSafety probada | HTTP en claro bloqueado por política de seguridad |
| 43 | Directorio/búsqueda de radios (Radio Browser), favoritos de radio | Probada automáticamente (lógica) | radio/RadioBrowser.kt, ui/radio/RadioSearchScreen.kt | RadioLogicTest (fixture JSON, parámetros), captura `search` | Consultas reales a la API no probadas desde el teléfono |
| 44 | Modo compacto / automóvil / horizontal-tablet | Implementada | PlayerScreen | Capturas `compactAndCar`, `landscape` | Modo auto ≠ Android Auto |
| 45 | Español (predeterminado), inglés, portugués + selector | Implementada | res/values*, SettingsScreen | — | Revisión nativa de traducciones pendiente |
| 46 | Calidad gráfica 3 niveles | Implementada | LocalQuality | — | Métricas FPS no medidas (sin dispositivo) |
| 47 | Vibración desactivable | Implementada | KbButton3D | — | — |
| 48 | Accesibilidad: etiquetas TalkBack, estados, 48 dp, setProgress | Implementada | componentes | — | Auditoría con TalkBack pendiente |
| 49 | Restaurar configuración (sección / total con confirmación) | Implementada | SettingsScreen | — | — |
| 50 | CI GitHub Actions (tests, lint, APK, AAB, artefactos) | Implementada | .github/workflows/android.yml | Mismos comandos verificados localmente | Firma solo con secretos |
| 51 | Red local SMB2/3, WebDAV, credenciales en Keystore | Pendiente | — | — | Fase 9 |
| 52 | Letras LRC/TXT/embebidas, karaoke | Pendiente | — | — | Fase 10 |
| 53 | Widgets (3 tamaños) | Pendiente | — | — | Fase 11 |
| 54 | Android Auto | Pendiente / Requiere autorización externa | — | — | Requiere revisión de Google |
| 55 | Chromecast | Pendiente | — | — | Requiere Google Cast SDK (servicios propietarios) |
| 56 | Editor de metadatos y portadas | Pendiente | — | — | Fase 8 |
| 57 | Detector de duplicados | Pendiente | — | — | Fase 8 |
| 58 | Playlists manuales guardadas + import/export M3U/M3U8 | Probada automáticamente (lógica) | playlist/Playlists.kt, PlaylistRepository, PlaylistsScreen | PlaylistTest (6 pruebas: JSON, M3U ida y vuelta, rutas, BOM/CRLF, ambigüedad) | Inteligentes, PLS y arrastrar para reordenar: pendientes. Uso en teléfono pendiente |
| 59 | Historial y estadísticas | Pendiente | — | — | Fase 8 |
| 60 | Copias de seguridad `.kbbackup` | Pendiente | — | — | Fase 12 |
| 61 | Exclusión de carpetas / carpetas SAF en biblioteca / escaneo cancelable | Pendiente | — | — | Fase 3b (Room) |

## Radio (v0.3.0)
| # | Funcionalidad | Estado | Archivos | Pruebas / evidencia | Limitaciones |
|---|---|---|---|---|---|
| R1 | Modos MÚSICA/RADIO con un solo motor (sin reproducción simultánea) | Implementada | PlaybackService, RadioEngine, ModeAwarePlayer | Compila; diseño de un único ExoPlayer | Prueba física pendiente |
| R2 | Selector PLAYER/RADIO (toque, mantener, LED, háptica, clic, animación desactivable) | Implementada | ui/components/ModeSelector.kt | Captura `mode_selector_states` y cabecera del reproductor | Háptica/sonido: prueba física pendiente |
| R3 | Guardar/restaurar cola y posición al cambiar de modo; última emisora | Implementada | RadioEngine.setMode | — | Física pendiente |
| R4 | Resolución HTTPS: redirecciones, HLS vs lista M3U, PLS, firma de audio, cancelación, timeout | Probada automáticamente | radio/StreamSniffer.kt | StreamResolverTest (12, servidor local), RadioLogicTest | — |
| R5 | Rechazo de http://, esquemas peligrosos, credenciales | Probada automáticamente | radio/UrlSafety.kt | urlSafetyVerdicts | — |
| R6 | Estados reales, reintentos 1-2-4…30 s, URL alternativa, reconexión de red, solo Wi-Fi | Implementada (backoff probado) | RadioEngine, RadioCore | backoffIsExponentialCappedAndLimited | Cambio Wi-Fi ↔ datos: física pendiente |
| R7 | Metadatos ICY / ID3 (HLS) | Implementada (parser probado) | RadioEngine.onMetadata, IcyParser | icySplitAndParse | Depende de cada emisora |
| R8 | 20 emisoras de fábrica + memorias preasignadas | Verificada parcialmente | assets/radio/default_stations.json | factoryCatalog…, RADIO_VALIDATION_REPORT (8/20 audio decodificado) | 12 sin verificar desde el entorno (proxy) |
| R9 | Fusión de catálogo sin duplicar/resucitar/pisar | Probada automáticamente | RadioLibrary.mergeCatalog | catalogUpdateDoesNot… | — |
| R10 | 20 memorias A/B (toque/mantener con confirmación) | Probada automáticamente (lógica) | RadioLibrary, MemoryBanks | memoriesAssignMoveClear, capturas | — |
| R11 | Favoritas con orden y grupos; recientes | Probada automáticamente (lógica) | RadioLibrary | favoritesToggleOrderGroups, recents… | — |
| R12 | Receptor Vintage (dial solo emisoras reales, perilla, vúmetros PCM) | Implementada | ui/radio/RadioScreen.kt | Capturas vintage/landscape/tablet; dialSteps… | Vúmetros: física pendiente |
| R13 | Receptor Digital (LCD, insignia, LIVE, espectro) | Implementada | RadioScreen.kt | Capturas digital | — |
| R14 | Frecuencia directa con selector si se repite | Probada automáticamente (lógica) | FrequencyDialog, byFrequency | frequencyLookupFindsSharedFrequency | — |
| R15 | Alta/edición con PROBAR RADIO; guardar sin verificar | Implementada | StationEditor | Captura `add_station` | Física pendiente |
| R16 | Búsqueda Radio Browser + vista previa + REPARAR EMISORA | Implementada | RadioController, RadioBrowser | Fixture JSON | API real no probada desde el teléfono |
| R17 | EQ compartido/independiente; visualizadores con PCM de la radio | Implementada | MainViewModel, PlaybackService | — | Física pendiente |
| R18 | Notificación, Bluetooth, foco de audio, auriculares desconectados → STOP | Implementada | ModeAwarePlayer, RadioEngine | — | Física pendiente |
| R19 | Temporizador de apagado con fundido | Implementada | RadioEngine.sleep, SleepDialog | — | Física pendiente |
| R20 | Consumo de datos estimado + medido | Implementada (estimación probada) | DataUsage, TransferListener | dataUsageEstimate | Medido: física pendiente |
| R21 | Importar M3U/PLS/JSON con vista previa; exportar JSON/M3U | Probada automáticamente (lógica) | radio/RadioIo.kt | importM3uPls…, backupExportImportRoundTrip | Selector SAF: física pendiente |
| R22 | Diagnóstico con redacción + COPIAR DIAGNÓSTICO | Implementada (redacción probada) | RadioController.diagnostics | redactionHidesSecrets | — |
| R23 | es/en/pt, TalkBack, reducir movimiento, horizontal/tablet | Implementada | strings, semantics | Capturas landscape/tablet | Auditoría TalkBack pendiente |

## Progreso calculado
- Reproductor (1–61, 37b): 62 funciones; #43 pasa a probada automáticamente (lógica) en v0.3.0.
- Radio (R1–R23): 23 funciones; con alguna prueba automática de su lógica: 14; solo implementadas: 9. Probadas físicamente: 0.
- Ninguna función de radio está marcada como probada en dispositivo.
  Ningún criterio de aceptación de fase que exija pruebas físicas está cumplido aún.
