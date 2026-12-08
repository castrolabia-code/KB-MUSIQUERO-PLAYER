# PROGRESS — checkpoints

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
