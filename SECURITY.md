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

## Pendiente
Credenciales SMB con Android Keystore (cuando exista la función), timeouts de red configurados por DataSource,
revisión de dependencias con OWASP/Dependabot.

## Reportar vulnerabilidades
Abrir un issue privado (security advisory) en el repositorio.
