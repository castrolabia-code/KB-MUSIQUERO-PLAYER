# Changelog

## [0.3.1] — 2026-12-08 (pedido del propietario)
### Cambiado
- Título más chico y en una sola línea: **KB MUSIQUERO PLAYER** en modo reproductor y **KB MUSIQUERO RADIO** en modo
  radio (también en el encendido). "MUSIQUERO" en Passion One Black (OFL) con relleno blanco, delineado negro y
  sombra roja, como el cartel del ícono; "KB" y "PLAYER"/"RADIO" en Montserrat ExtraBold.
- Se quita el cartel del nombre de edición ("Versión Pedro") de las pantallas y su sección de Configuración.
- Ícono privado del lanzador: nueva opción `-PkbPrivateIconBg` (color de fondo de la capa adaptativa). El ícono con
  la ilustración personal se genera solo en el APK privado; el repositorio público no la contiene.

## [0.3.0] — 2026-12-08 — RADIO
### Agregado
- **Modo RADIO integrado** en el mismo reproductor (mismo ExoPlayer/MediaSession: nunca suenan dos cosas a la vez).
- **Selector PLAYER / RADIO** en la cabecera: toque = cambiar de modo, mantener = ajustes del modo activo; LED,
  háptica y clic opcionales; transición de ~250 ms desactivable; fundidos sin superposición. Conserva cola,
  posición y última emisora; sigue sonando solo si el modo anterior sonaba.
- Streaming HTTPS: MP3, AAC, HLS, listas M3U/PLS (detectadas por contenido), redirecciones seguras, metadatos ICY/ID3,
  estados reales, reintentos con espera progresiva, URL alternativa, reconexión al cambiar Wi-Fi ↔ datos,
  STOP que libera la red.
- 20 emisoras argentinas de fábrica en memorias 01–20 (ver RADIO_STATIONS.md / RADIO_VALIDATION_REPORT.md).
- Receptor **Vintage** (dial con emisoras reales, perilla, vúmetros con nivel real del PCM) y **Digital** (LCD,
  insignia, LIVE, espectro real). Acabados: tema actual / nogal / acero.
- Biblioteca de emisoras: pestañas Todas/AM/FM/Online/Favoritas/Memorias/Recientes/Mis radios/Buscar; favoritas con
  orden y grupos; alta/edición con PROBAR RADIO; eliminar con confirmación.
- Búsqueda en **Radio Browser** con filtros, categorías, paginación, vista previa y REPARAR EMISORA con confirmación.
- Temporizador de apagado (15–120 min o personalizado), consumo de datos (estimado + medido), solo Wi-Fi, aviso de
  datos móviles, importar/exportar (M3U, PLS, copia JSON con vista previa), diagnóstico redactado con COPIAR.
- EQ compartido o independiente para la radio; visualizadores con el audio real de la radio.
- `tools/validate_radios.py`: validación reproducible que exige audio decodificado.
### Cambiado
- Las capturas del reproductor muestran el nuevo selector en la cabecera (único cambio visual del modo música).
- versionCode 4, versionName 0.3.0.

## [0.2.0] — 2026-12-08
### Cambiado (pedido del propietario)
- Ícono del lanzador: el nombre bajo el ícono es **MUSIQUERO**; la app sigue llamándose KB MUSIQUERO PLAYER.
- Título **KB MUSIQUERO PLAYER** en letra grafiti (Sedgwick Ave Display, OFL): "MUSIQUERO" grande y "KB"/"PLAYER"
  como tags, extrusión 3D con sombra, contorno exterior claro, delineado oscuro y relleno multicolor con brillo.
- Se quita la cara del cuerpo de la app: sin emblema con foto en el logo y el recuadro muestra portadas por
  defecto (la foto se ve como velo/transparencia). El recuadro con foto sigue disponible si se elige.
### Agregado (Fase 8, parte 1)
- Playlists guardadas: guardar la cola, reproducir, agregar a la cola, renombrar, quitar canciones, eliminar
  (con confirmación; nunca borra archivos), "Agregar a playlist" desde la biblioteca.
- Importar M3U/M3U8 (UTF-8, BOM, CRLF, rutas Windows/relativas resueltas contra la biblioteca; nombres ambiguos y
  http:// sin cifrar se informan como no encontrados) y exportar M3U8.

## [0.1.1] — 2026-12-08 (correcciones pedidas por el propietario)
### Cambiado
- Volumen inicial del reproductor al **50 %** (antes 100 %); se guarda aparte de la cola.
- EQ plano = paso directo bit a bit: el limitador suave ya no actúa si no hay ganancias (antes comprimía picos
  por encima de −1 dBFS aun con el EQ plano, posible causa de la "saturación"). Rodilla del limitador a −0,5 dBFS.
- Logotipo nuevo: emblema circular con imagen propia + palabra **MUSIQUERO** en Anton (OFL), con relleno/contorno
  elegidos por contraste WCAG para que se lea en los 20 temas (prueba automática + captura `logos_all20`).
- Títulos de pantallas y secciones en Montserrat (OFL); color de título calculado por contraste.
- Nombre de edición: color "Automático" por defecto (legible en todos los temas) y contorno automático si el color
  elegido contrasta poco.
- Configuración: secciones desplegables (Logotipo, Nombre de edición y Fotografía cerradas por defecto) con
  sub-grupos desplegables.
### Agregado
- **Velo fotográfico**: la foto se dibuja como transparencia sobre toda la app (intensidad, zona: toda/mitad/franja
  superior, desvanecido inferior, en todas las pantallas o solo el reproductor). No bloquea toques.
- Vista previa de la foto en Configuración. Al elegir "Fondo", la carcasa pasa a 55 % para que la foto se vea.
- Imagen de logotipo independiente (o "usar mi foto principal"), zoom y encuadre vertical.
- Compilación privada local: `-PkbPrivateLogo` además de `-PkbPrivatePhoto` incrusta las imágenes como assets
  solo en ese APK (generados en `build/`, nunca versionados).
### Corregido
- El cursor del campo "Nombre de edición" saltaba al escribir (el valor volvía desde DataStore). Ahora el campo
  tiene estado local. Los sliders de ajustes también usan estado local mientras se arrastran.

## [0.1.0] — 2026-12-08
### Agregado
- Proyecto Android (Kotlin, Compose, Media3 1.5.1), minSdk 29.
- Servicio de reproducción con MediaSession, cola persistente, velocidad, volumen, shuffle/repeat.
- Ecualizador DSP de 10 bandas + graves/agudos + anti-clipping, 20 presets.
- Captura PCM y analizador FFT; 20 visualizadores; modo pantalla completa.
- 20 temas originales, editor de skins por componentes, formato `.kbskin` validado.
- Fotografía personal con 5 modos, ajustes y 10 filtros locales; nombre de edición personalizable.
- Biblioteca MediaStore con vistas, búsqueda, orden y favoritos.
- Modos completo, compacto, automóvil y horizontal/tablet. Splash de encendido.
- Español, inglés y portugués. CI con GitHub Actions. 35 pruebas unitarias + capturas Paparazzi.
