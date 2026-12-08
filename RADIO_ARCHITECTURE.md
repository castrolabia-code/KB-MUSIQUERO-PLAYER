# RADIO_ARCHITECTURE — modo RADIO integrado (v0.3.0)

La radio **no es una app aparte**: vive dentro de KB MUSIQUERO PLAYER y comparte el mismo motor de audio.

## Principio: un solo dueño de la reproducción
```
UI (Compose)                      Servicio (PlaybackService)
 ModeSelector ─┐                   ┌─ ExoPlayer ÚNICO (+ EqAudioProcessor + TapAudioProcessor)
 RadioScreen ──┼─ PlayerConnection ┤─ ModeAwarePlayer (ForwardingPlayer) → MediaSession / notificación / Bluetooth
 PlayerScreen ─┘  (MediaController │─ RadioEngine (estado de radio, reintentos, red, metadatos, temporizador)
                   + KbCommands)   └─ EngineBus (StateFlow en memoria: servicio publica, UI observa)
```
- Música y radio usan **el mismo `ExoPlayer`**: es imposible que suenen a la vez.
- Los comandos propios (`KbCommands`: SET_MODE, RADIO_PLAY, RADIO_STOP, RADIO_RETRY, RADIO_STEP, SLEEP) viajan como
  `SessionCommand` y **solo se aceptan del propio paquete**; otras apps conectadas a la sesión no los ven.
- `ModeAwarePlayer` adapta los botones del sistema (notificación, auriculares, Bluetooth) al modo activo:
  en RADIO, *play* = reconectar, *pausa/stop* = **STOP real (libera la red)**, *siguiente/anterior* = emisora real
  siguiente/anterior de la banda. Si otra app (o el sistema) manda canciones, el servicio vuelve a modo MÚSICA.

## Cambio de modo (selector PLAYER / RADIO)
1. Fundido de salida (≈160 ms) del modo actual — nunca hay superposición.
2. MÚSICA → RADIO: se guarda la cola, el índice y la posición (`saveQueue`); se detiene ExoPlayer.
   RADIO → MÚSICA: se detiene el stream (libera la red) y se restaura la cola en su posición.
3. Se aplica el EQ del modo (compartido o independiente, según ajuste).
4. Si el modo anterior estaba sonando, el nuevo arranca con fundido de entrada (≈250 ms); si no, queda detenido.
5. Un error de radio nunca bloquea: el selector sigue respondiendo y la música se restaura igual.
- Pulsación corta: alterna. Pulsación larga: ajustes del modo activo. LED verde/rojo, háptica y clic opcionales,
  animación de ~250 ms desactivable (y anulada con "reducir movimiento").
- **Sin autoarranque**: al abrir la app en modo RADIO la emisora queda cargada pero no conecta hasta pulsar PLAY.

## Resolución de streams (`radio/StreamSniffer.kt` → `StreamResolver`)
- Solo `https://`. Se rechazan `http://`, `file:`, `content:`, `javascript:`, `rtsp:`, URLs con credenciales y
  largos > 2048. El tráfico en claro sigue **deshabilitado globalmente** (`network_security_config`); no hay excepciones.
- Redirecciones manuales (máx. 6), **nunca de HTTPS a HTTP**. Se registran (redactadas) para el diagnóstico.
- El tipo se decide por **contenido**, no por extensión: `#EXT-X-` ⇒ HLS (un stream), `#EXTM3U`/lista de URLs ⇒
  lista M3U de emisoras, `[playlist]` ⇒ PLS, firmas ID3/ADTS/MPEG/Ogg/FLAC/MPEG-TS o `audio/*` ⇒ audio.
  Las listas se desarman y se prueba cada URL (profundidad ≤ 3, hasta 5 candidatas).
- Cancelación: cambiar de emisora corta la conexión en curso.
- ExoPlayer usa `DefaultHttpDataSource` con User-Agent identificable
  (`KBMusiqueroPlayer/<versión> (Android; +repo)`), tiempos de conexión/lectura configurables y
  `allowCrossProtocolRedirects=false`. Un `TransferListener` cuenta los bytes reales de red de la sesión.

## Estados y errores
`IDLE, CONNECTING, BUFFERING, PLAYING, RECONNECTING, STOPPED, ERROR, NO_CONNECTION, UNAVAILABLE`.
Errores tipados (`RadioErrorKind`): sin red, solo-Wi-Fi, timeout, HTTP n, no es audio, texto claro, URL inválida,
TLS, decodificador, el servidor cerró, desconocido. Reintentos con espera 1-2-4-8-16-30 s (máx. configurable,
5 por defecto); la URL alternativa se prueba una vez por ciclo. `NetworkCallback` reconecta al volver la red o al
pasar Wi-Fi ↔ datos; con "solo Wi-Fi" no se usa red medida.

## Metadatos
ICY (`IcyInfo`, cabeceras `icy-name/genre/br`) e ID3 en HLS (`TIT2`/`TPE1`). Se muestran **solo** si la emisora los
envía; si no: "Información no proporcionada por la emisora". Logos: no se descargan; se dibuja una insignia generada
con iniciales (también para la notificación).

## Biblioteca (`radio/RadioLibrary.kt`, `RadioRepository.kt`)
JSON en almacenamiento privado (`radio_library.json`), escritura atómica; si se corrompe se guarda una copia
`.corrupt` y se arranca del catálogo. 20 memorias (bancos A/B), favoritas con orden y grupos, recientes (30),
emisoras borradas de fábrica (no resucitan), `customized` (el catálogo no pisa cambios del usuario),
deduplicación por URL normalizada (sin parámetros de sesión) o UUID de Radio Browser.

## Radio Browser (`radio/RadioBrowser.kt`)
Descubrimiento de servidores (`all.api.radio-browser.info/json/servers`, con lista de respaldo y validación del
nombre), búsqueda paginada (30), filtros (nombre, país, provincia, idioma, género/etiqueta, formato, bitrate
mínimo, frecuencia por nombre, orden), categorías, caché LRU (60 entradas, 10 min), debounce 450 ms, cancelación.
Solo se ofrecen resultados con URL HTTPS. Se guarda el `stationuuid` para REPARAR EMISORA (nunca reemplaza una URL
sin confirmación; la anterior queda como alternativa).

## Archivos
`radio/*` (lógica pura, probada en JVM) · `playback/RadioEngine.kt`, `EngineBus.kt`, `PlaybackService.kt` ·
`ui/RadioController.kt` · `ui/components/ModeSelector.kt` · `ui/radio/*` (receptor Vintage/Digital, biblioteca,
búsqueda, ajustes, diagnóstico) · `assets/radio/default_stations.json` · `tools/validate_radios.py`.
