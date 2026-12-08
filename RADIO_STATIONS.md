# RADIO_STATIONS — catálogo de fábrica (20 emisoras argentinas)

Archivo: `app/src/main/assets/radio/default_stations.json` (`catalogVersion` 1). Cada emisora viene precargada en
una memoria (01–20). Las URLs son las públicas que usan los reproductores web de cada emisora; **no se inventaron
ni se reemplazaron**. Estado de la última validación: ver `RADIO_VALIDATION_REPORT.md` (8 OK, 11 bloqueadas por el
proxy del entorno de prueba, 1 falla de conectividad del entorno; ninguna confirmada como caída).

| Mem. | Emisora | Banda / frecuencia | Ciudad | Género | Host del stream | Validación 2026-12-08 |
|---|---|---|---|---|---|---|
| 01 | Radio Mitre | AM 790 | Buenos Aires | Noticias | `playerservices.streamtheworld.com` | BLOQUEADA |
| 02 | Radio Rivadavia | AM 630 | Buenos Aires | Noticias y deportes | `playerservices.streamtheworld.com` | BLOQUEADA |
| 03 | Radio Continental | AM 590 | Buenos Aires | Información general | `frontend.radiohdvivo.com` | BLOQUEADA |
| 04 | Radio La Red | AM 910 | Buenos Aires | Deportes | `playerservices.streamtheworld.com` | BLOQUEADA |
| 05 | Radio Nacional | AM 870 | Buenos Aires | Cultura e información | `sa.mp3.icecast.magma.edge-access.net` | OK |
| 06 | Radio 10 | AM 710 | Buenos Aires | Noticias | `radio10.stweb.tv` | OK |
| 07 | AM 750 | AM 750 | Buenos Aires | Actualidad | `playerservices.streamtheworld.com` | BLOQUEADA |
| 08 | Cadena 3 | AM 700 | Córdoba | Noticias y música | `liveradio.mediainbox.net` | OK |
| 09 | Aspen | FM 102.3 | Buenos Aires | Clásicos internacionales | `playerservices.streamtheworld.com` | BLOQUEADA |
| 10 | La 100 | FM 99.9 | Buenos Aires | Pop | `playerservices.streamtheworld.com` | BLOQUEADA |
| 11 | Rock & Pop | FM 95.9 | Buenos Aires | Rock | `playerservices.streamtheworld.com` | BLOQUEADA |
| 12 | Metro | FM 95.1 | Buenos Aires | Entretenimiento y música | `playerservices.streamtheworld.com` | BLOQUEADA |
| 13 | Blue FM | FM 100.7 | Buenos Aires | Pop y clásicos | `playerservices.streamtheworld.com` | BLOQUEADA |
| 14 | Radio Disney | FM 94.3 | Buenos Aires | Pop | `playerservices.streamtheworld.com` | BLOQUEADA |
| 15 | Urbana Play | FM 104.3 | Buenos Aires | Entretenimiento | `live-ar1.cdnrad.com` | OK |
| 16 | Pop Radio | FM 101.5 | Buenos Aires | Pop | `popradio.stweb.tv` | OK |
| 17 | Radio con Vos | FM 89.9 | Buenos Aires | Actualidad | `server1.stweb.tv` | OK |
| 18 | Milenium | FM 106.7 | Buenos Aires | Música y actualidad | `sonicpanel.hostradios.com` | OK |
| 19 | Radio Boing | FM 97.3 | Rosario | Música y entretenimiento | `streaming.redboing.com` | OK |
| 20 | Planeta Cuarteto | FM 100.3 | Córdoba | Cuarteto | `streaming.radiosenlinea.com.ar:10763` | FALLA |

## Reglas de mantenimiento
- Reemplazar una URL **solo** por otra de la **misma emisora**, con evidencia (audio decodificado por
  `tools/validate_radios.py`) y registrándolo en este archivo y en el informe.
- Subir `catalogVersion` al cambiar el catálogo: la fusión agrega emisoras nuevas, actualiza las no personalizadas,
  no resucita las borradas por el usuario y no toca sus memorias.
- Las emisoras pueden emitir su propia publicidad; la app no agrega ni filtra anuncios.
- Logos: no se incluyen (marcas de terceros). La app dibuja una insignia con iniciales.
