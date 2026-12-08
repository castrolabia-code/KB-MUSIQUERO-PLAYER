# Checklist de release

## Antes de publicar
- [ ] Todas las pruebas automáticas en verde en CI.
- [ ] Keystore de distribución creado y guardado fuera del repo; secretos configurados.
- [ ] `versionCode`/`versionName` actualizados; CHANGELOG.
- [ ] Política de privacidad publicada en URL accesible.
- [ ] Recursos Play: icono 512×512, gráfico 1024×500, capturas reales de dispositivo (no solo Paparazzi).
- [ ] Autorización expresa del propietario para publicar (no se publica automáticamente).

## Pruebas físicas pendientes (para el propietario) — marcar con fecha y dispositivo
| Prueba | Resultado |
|---|---|
| Reproducir MP3, AAC/M4A, FLAC, OGG, OPUS, WAV reales | |
| Archivo corrupto / formato no soportado muestra error sin cerrar la app | |
| EQ: mover 62 Hz y 8 kHz se oye claramente; Flat = sin cambio | |
| Visualizador reacciona y está sincronizado (ajustar "Sincronía visual") | |
| Reproducción con pantalla apagada 30 min | |
| Notificación y controles de pantalla bloqueada | |
| Auriculares cableados: pausa al desconectar; botón play/pausa | |
| Bluetooth: controles y metadatos | |
| USB Audio (DAC) | |
| Llamada entrante pausa y reanuda | |
| Cola restaurada tras cerrar la app | |
| Foto: elegir, filtros, fondo con desenfoque (Android 12+) | |
| Exportar/importar `.kbskin` con y sin foto | |
| Rotación y tablet | |
| Vibración on/off | |
| TalkBack recorre controles con nombres y estados | |
| Consumo de batería 1 h (pantalla apagada) | |
| Fabricantes con ahorro agresivo (Xiaomi/Samsung/Huawei) | |
