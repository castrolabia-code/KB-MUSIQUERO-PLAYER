# PROGRESS — checkpoints

## Checkpoint 5 — 2026-12-08 (v0.3.1)
- Título compacto KB MUSIQUERO PLAYER / RADIO (Passion One Black + Montserrat), sin cartel de edición.
- Ícono del lanzador con la ilustración del propietario solo en APK privado (`-PkbPrivateIcon`, `-PkbPrivateIconBg`).

## Checkpoint 4 — 2026-12-08 (v0.3.0: RADIO)
- Fases 0–12 de la expansión RADIO + selector PLAYER/RADIO implementadas en el proyecto existente (sin app aparte).
- Verificado: `testDebugUnitTest` 105 pruebas 0 fallos (34 nuevas de radio + 15 capturas de radio), `lintDebug` 0
  errores, `assembleDebug`, `assembleRelease`.
- Validación externa de emisoras: 8/20 audio decodificado; 12 sin verificar por el proxy del entorno (ver informe).
- Pendiente físico (no aprobado): todo lo de radio en teléfono (ver TEST_REPORT).
- Siguiente: probar el APK en el teléfono; correr `tools/validate_radios.py` desde Argentina.

## Checkpoint 3 — 2026-12-08 (v0.2.0)
- Pedido del propietario: ícono con etiqueta "MUSIQUERO"; título grafiti KB MUSIQUERO PLAYER con sombra y
  delineado; sin cara como ícono en el cuerpo (el emblema con foto del checkpoint 2 se retiró; el recuadro muestra
  portadas por defecto; la foto queda como velo).
- Fase 8 parte 1: playlists guardadas + M3U import/export (PlaylistTest).
- Pendiente de Fase 8: playlists inteligentes, PLS, reordenar arrastrando, historial/estadísticas.

## Checkpoint 2 — 2026-12-08 (v0.1.1: correcciones del propietario)
Pedidos atendidos: volumen 50 % por defecto; foto como transparencia sobre toda la app (velo con opciones);
Logotipo/Nombre de edición/Fotografía desplegables; cursor del nombre de edición corregido; tipografías Anton +
Montserrat con contraste calculado en los 20 temas; logotipo con imagen del propietario + "MUSIQUERO".
- La imagen del logotipo es personal → NO está en el repo. Se carga en Configuración → Logotipo o se incrusta en
  un APK privado local con `-PkbPrivateLogo` (ver BUILD_INSTRUCTIONS).
- Verificado: `testDebugUnitTest` (50 pruebas en v0.1.1; 56 en v0.2.0, 0 fallos, incluye `logoIsReadableOnAllThemes` y
  `flatEqIsBitTransparent`), `lintDebug` 0 errores, `assembleDebug`, `assembleRelease`.
- Pendiente físico: confirmar en el teléfono que ya no satura, que el velo se ve bien y que el cursor no salta.
- Siguiente: Fase 3b / Fase 8 según ROADMAP.


## Checkpoint 1 — 2026-12-08 (sesión cloud inicial)
**Repositorio**: estaba vacío → proyecto inicializado (`com.castrolabs.kbmusiquero`).

### Fases
| Fase | Estado |
|---|---|
| 0 Auditoría/arquitectura | Completa (ARCHITECTURE.md, matriz, licencias) |
| 1 Identidad visual | Completa a nivel de render (capturas); revisión en dispositivo pendiente |
| 2 Motor de reproducción | Implementada; pruebas físicas pendientes |
| 3 Biblioteca | Parcial: MediaStore + vistas + búsqueda; falta índice Room, carpetas SAF, exclusiones |
| 4 EQ/DSP | Completa y probada con señales sintéticas; medición en dispositivo pendiente |
| 5 Foto y nombre | Implementada (desenfoque solo Android 12+) |
| 6 Temas y skins | Implementada (20 temas, mezclador, .kbskin) |
| 7 Visualizadores | Implementada (20), análisis probado; FPS en dispositivo pendiente |
| 8 Playlists/estadísticas/metadatos | Pendiente (solo cola persistente) |
| 9 Red/radio | Parcial: URL HTTPS manual. SMB y directorio pendientes |
| 10 Letras | Pendiente |
| 11 Integraciones | Parcial: modo auto/compacto/horizontal. Widgets, Auto, Cast pendientes |
| 12 Config/idiomas/backups | Parcial: config + 3 idiomas. Backups pendientes |
| 13 Optimización | Pendiente (requiere dispositivo para profiling) |
| 14 Entrega | APK debug, APK/AAB release sin firmar generados localmente; CI configurado |

### Resultados verificados en esta sesión
- `./gradlew testDebugUnitTest` → 35 pruebas unitarias OK + 10 capturas Paparazzi renderizadas.
- `./gradlew lintDebug` → 0 errores (avisos: versiones de dependencias más nuevas disponibles, recursos sin usar).
- `assembleDebug` OK · `assembleRelease` OK (APK sin firmar 5,4 MB, R8 activo) · `bundleRelease` OK (AAB 6,5 MB, sin firma de distribución).

### Bloqueos
- Sin KVM → no hay emulador: ninguna prueba instrumentada ni física.
- Sin claves de firma → AAB no apto para Play (ver RELEASE_CHECKLIST).
- Foto de Pedro: el repo es público → no se versiona. Se carga desde la app.

### Próximos pasos (orden sugerido)
1. Prueba física del APK debug (checklist) y ajustar latencia del visualizador por defecto.
2. Fase 3b: índice Room + carpetas SAF + exclusiones + escaneo incremental cancelable.
3. Fase 8: playlists guardadas/inteligentes, M3U, historial/estadísticas, favoritos en UI del reproductor.
4. Fase 9: SMB2/3 (evaluar smbj, Apache 2.0) + credenciales cifradas con Keystore; directorio de radio.
5. Fase 10–12: letras LRC, widgets Glance, `.kbbackup`.
6. Actualizar toolchain en bloque (AGP/Kotlin/Compose/Media3) y re-verificar.
