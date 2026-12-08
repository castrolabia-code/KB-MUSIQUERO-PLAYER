# RADIO_VALIDATION_REPORT — catálogo de fábrica (20 emisoras)

Fecha de la corrida: **2026-12-08 15:24 UTC**. Herramienta: `tools/validate_radios.py` (Python 3 + `requests` + ffmpeg/ffprobe).
Entorno: contenedor de desarrollo en la nube **fuera de Argentina**, con salida a Internet a través de un proxy con lista
de hosts permitidos.

## Criterio
Una emisora es **OK** solo si se descargaron segundos reales del stream (progresivo o segmentos HLS) y **ffmpeg decodificó
≥ 4 s de audio PCM**. Un HTTP 200 no alcanza. Se registran redirecciones, Content-Type, tipo detectado por
contenido (HLS / M3U / PLS / progresivo), códec, frecuencia, bitrate y metadatos ICY.

- **OK**: audio decodificado.
- **BLOQUEADA**: el proxy del entorno de prueba rechazó el host final (no es una falla de la emisora; **sin verificar**).
- **FALLA**: el servidor respondió pero no se obtuvo audio, o la conexión fue rechazada.

## Resumen
- **8/20 OK** (audio decodificado en esta corrida).
- **11 BLOQUEADAS** en este entorno: 10 de StreamTheWorld (`playerservices.streamtheworld.com` responde 302 hacia hosts
  dinámicos `NNNNN.live.streamtheworld.com`, distintos en cada pedido, que el proxy no permite) y Radio Continental
  (302 hacia `edge02.radiohdvivo.com`). La primera etapa (redirección 302) **sí** fue verificada; el audio **no**.
- **1 FALLA de conectividad**: Planeta Cuarteto usa el puerto 10763, que el proxy corta. Sin verificar.
- **No se reemplazó ninguna URL**: no hay evidencia de que alguna esté caída; reemplazarla sería inventar un problema.
  La app trae REPARAR EMISORA (Radio Browser, con confirmación) para cuando una URL deje de funcionar en el teléfono.

## Resultados
| # | Emisora | Resultado | Tipo | Códec | Bitrate | Audio decodificado | ICY / título | Redirecciones | Detalle | Fecha |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | Radio Mitre | **BLOQUEADA** | — | — | — | — s | — / — | 0 | proxy del entorno de CI rechaza el host 24233.live.streamtheworld.com | 2026-12-08 15:24 UTC |
| 2 | Radio Rivadavia | **BLOQUEADA** | — | — | — | — s | — / — | 0 | proxy del entorno de CI rechaza el host 26453.live.streamtheworld.com | 2026-12-08 15:24 UTC |
| 3 | Radio Continental | **BLOQUEADA** | — | — | — | — s | — / — | 0 | proxy del entorno de CI rechaza el host edge02.radiohdvivo.com | 2026-12-08 15:24 UTC |
| 4 | Radio La Red | **BLOQUEADA** | — | — | — | — s | — / — | 0 | proxy del entorno de CI rechaza el host 27573.live.streamtheworld.com | 2026-12-08 15:24 UTC |
| 5 | Radio Nacional | **OK** | PROGRESSIVE | mp3 | 60926 | 19.17 s | AM870 / — | 0 |  | 2026-12-08 15:24 UTC |
| 6 | Radio 10 | **OK** | HLS | aac | 50459 | 11.98 s | — / — | 0 |  | 2026-12-08 15:24 UTC |
| 7 | AM 750 | **BLOQUEADA** | — | — | — | — s | — / — | 0 | proxy del entorno de CI rechaza el host 24463.live.streamtheworld.com | 2026-12-08 15:24 UTC |
| 8 | Cadena 3 | **OK** | PROGRESSIVE | mp3 | 32000 | 20.58 s | — / — | 1 |  | 2026-12-08 15:24 UTC |
| 9 | Aspen | **BLOQUEADA** | — | — | — | — s | — / — | 0 | proxy del entorno de CI rechaza el host 27693.live.streamtheworld.com | 2026-12-08 15:24 UTC |
| 10 | La 100 | **BLOQUEADA** | — | — | — | — s | — / — | 0 | proxy del entorno de CI rechaza el host 27403.live.streamtheworld.com | 2026-12-08 15:24 UTC |
| 11 | Rock & Pop | **BLOQUEADA** | — | — | — | — s | — / — | 0 | proxy del entorno de CI rechaza el host 27393.live.streamtheworld.com | 2026-12-08 15:24 UTC |
| 12 | Metro | **BLOQUEADA** | — | — | — | — s | — / — | 0 | proxy del entorno de CI rechaza el host 27403.live.streamtheworld.com | 2026-12-08 15:24 UTC |
| 13 | Blue FM | **BLOQUEADA** | — | — | — | — s | — / — | 0 | proxy del entorno de CI rechaza el host 24453.live.streamtheworld.com | 2026-12-08 15:24 UTC |
| 14 | Radio Disney | **BLOQUEADA** | — | — | — | — s | — / — | 0 | proxy del entorno de CI rechaza el host 24413.live.streamtheworld.com | 2026-12-08 15:24 UTC |
| 15 | Urbana Play | **OK** | HLS | aac | 47978 | 9.98 s | — / — | 0 |  | 2026-12-08 15:24 UTC |
| 16 | Pop Radio | **OK** | HLS | aac | 98413 | 11.98 s | — / — | 0 |  | 2026-12-08 15:24 UTC |
| 17 | Radio con Vos | **OK** | HLS | aac | 65622 | 11.98 s | — / — | 0 |  | 2026-12-08 15:24 UTC |
| 18 | Milenium | **OK** | PROGRESSIVE | aac | 31972 | 24.33 s | Orban Opticodec-PC Encoder / Hi-Fi Internet Stream | 0 |  | 2026-12-08 15:24 UTC |
| 19 | Radio Boing | **OK** | PROGRESSIVE | mp3 | 128000 | 14.98 s | Radio Boing 97.3 Rosario / — | 0 |  | 2026-12-08 15:25 UTC |
| 20 | Planeta Cuarteto | **FALLA** | — | — | — | — s | — / — | 0 | conexión reiniciada (puerto 10763 no permitido por el proxy del entorno de CI) | 2026-12-08 15:25 UTC |

## Hallazgo técnico usado en la app
Los servidores Nimble (Radio 10, Pop Radio, Radio con Vos) atan la sesión HLS (`nimblesessionid`) a la conexión/IP: sin
conexiones persistentes, el manifiesto llega vacío y los segmentos devuelven 403. El script usa `requests.Session`;
en la app, ExoPlayer reutiliza conexiones y el teléfono mantiene una IP estable.

## Cómo repetir la validación desde Argentina
```bash
pip install requests
python3 tools/validate_radios.py --seconds 8 --out RADIO_VALIDATION_REPORT_AR.md --json resultado.json
```
Requiere ffmpeg y ffprobe en el PATH. Para probar solo algunas: `--only f_mitre,f_la100`.
