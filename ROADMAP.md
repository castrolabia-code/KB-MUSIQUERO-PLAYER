# ROADMAP

Estado detallado en `FEATURE_MATRIX.md`. Orden previsto de las próximas iteraciones:

1. **Validación física v0.1** — instalar APK debug, ejecutar checklist de `RELEASE_CHECKLIST.md`, calibrar latencia del visualizador.
2. **Biblioteca 3b** — Room (índice, FTS para búsqueda), WorkManager para escaneo incremental cancelable con progreso,
   carpetas manuales SAF, exclusión de carpetas, paginación (Paging 3). Prueba con 1k/5k/10k/25k pistas sintéticas.
3. **Playlists y estadísticas (Fase 8)** — playlists manuales (arrastrar y soltar), inteligentes (reglas combinables),
   M3U/M3U8/PLS import/export, historial (criterio: escuchada = ≥50 % o ≥4 min), gráficos por tema, borrar/desactivar historial.
4. **Metadatos (Fase 8)** — lectura/escritura de etiquetas (evaluar jaudiotagger, LGPL), correcciones locales,
   portadas, detector de duplicados (nombre, título+artista, duración, tamaño, hash), sin borrado automático.
5. **Red (Fase 9)** — SMB2/3 (smbj, Apache 2.0) sin SMB1, WebDAV, favoritos, credenciales con Android Keystore,
   DataSource Media3 por streaming; radio con directorio comunitario verificado.
6. **Letras (Fase 10)** — LRC/TXT/embebidas, ajuste de sincronía, karaoke a pantalla completa.
7. **Integraciones (Fase 11)** — widgets Glance (3 tamaños), Android Auto (MediaLibraryService), Chromecast (evaluar),
   salidas de audio.
8. **Backups (Fase 12)** — `.kbbackup` versionado con restauración selectiva (sin contraseñas, fotos opcionales).
9. **Optimización (Fase 13)** — Macrobenchmark/baseline profiles, perfilado de memoria y batería en dispositivo.
10. **Toolchain** — actualizar AGP/Kotlin/Compose/Media3 a las últimas estables en un solo cambio verificado.
11. **WMA** — evaluar extensión FFmpeg de Media3 y su licencia antes de declarar soporte.
