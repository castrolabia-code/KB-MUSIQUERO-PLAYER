# Changelog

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
