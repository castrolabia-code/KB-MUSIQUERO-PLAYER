# Seguridad

## Modelo
App offline-first, sin backend, sin cuentas. Superficies de entrada: archivos de audio, imágenes, `.kbskin`, URLs de radio.

## Medidas implementadas
- **Permisos mínimos**: READ_MEDIA_AUDIO (≤32: READ_EXTERNAL_STORAGE), notificaciones, servicio en primer plano de
  reproducción, Internet. Sin cámara, micrófono, ubicación, contactos ni MANAGE_EXTERNAL_STORAGE.
- **`.kbskin`**: lista blanca de nombres, sin rutas ni `..` (zip-slip), máx. 8 entradas, 4 MiB/entrada, 10 MiB total
  medidos al descomprimir (zip-bomb), manifiesto ≤64 KiB, versión de formato validada, componentes validados contra
  lista conocida, ids por regex, imágenes verificadas por firma mágica y luego decodificadas con límite de píxeles.
  Sin código, scripts ni extensiones dinámicas. Pruebas: `SkinSecurityTest`.
- **Imágenes**: decodificación con tamaño objetivo (≤1600 px) o `inSampleSize`; rechazo >80 MP.
- **Red**: tráfico en claro deshabilitado (`network_security_config`). URLs manuales solo `https://`.
  Consecuencia conocida: radios solo-HTTP no funcionan (decisión de seguridad; ver ROADMAP).
- **Datos**: `allowBackup=false`; reglas de extracción excluyen fotos. Foto guardada en almacenamiento interno privado.
- **Secretos**: ninguno en el código. Firma por variables de entorno/GitHub Secrets.
- **Servicio exportado**: `PlaybackService` exportado como exige Media3 para controladores (Bluetooth/Auto/sistema).

## Radio (v0.3.0)
- Solo HTTPS; el tráfico en claro sigue deshabilitado globalmente; redirecciones manuales sin bajar a HTTP; se
  rechazan `file:`, `content:`, `javascript:`, `rtsp:` y URLs con usuario/contraseña. TLS con validación normal
  (no se desactiva nunca).
- Comandos de sesión propios aceptados solo desde el paquete de la app.
- Importaciones (M3U/PLS/JSON) ≤ 2 MB, con vista previa; IDs validados por regex; límites de longitud y de 2000 emisoras.
- Respuestas de Radio Browser ≤ 4 MB; nombres de servidor validados contra `*.api.radio-browser.info`.
- Diagnóstico: tokens, claves, firmas, sesiones y credenciales de URLs se reemplazan por `***`; se copia al
  portapapeles, nunca se envía.
- Sin mecanismos para eludir autenticación, restricciones geográficas ni protección de contenido.
- Permiso nuevo: `ACCESS_NETWORK_STATE` (detectar Wi-Fi/datos y reconectar).

## Pendiente
Credenciales SMB con Android Keystore (cuando exista la función), timeouts de red configurados por DataSource,
revisión de dependencias con OWASP/Dependabot.

## Reportar vulnerabilidades
Abrir un issue privado (security advisory) en el repositorio.
