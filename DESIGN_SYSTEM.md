# Sistema de diseño

## Principios
Producto físico de audio en pantalla táctil: carcasa con relieve, paneles hundidos, botones con recorrido,
iluminación superior y sombras ambientales. Juvenil, urbano y legible.

## Componentes (ui/components)
| Componente | Descripción |
|---|---|
| `kbShell` | Carcasa: degradado de luz (claro→base→oscuro), textura del material, bisel superior iluminado, sombra inferior, sombra ambiental en capas. |
| `kbInset` | Panel hundido (display, EQ, playlist) con sombra interior y reflejo de borde. |
| `KbButton3D` | Botón con "lado" visible, hundimiento animado (spring) al presionar, brillo especular, 8 estilos de material (GLOSSY, METAL, CHROME, COMIC, NEON, CRYSTAL, WOOD, SOFT). Estado activo = LED + anillo (no solo color). Háptica configurable. Mínimo 48 dp. |
| `GraffitiLogo` | Logotipo multicolor por letra con extrusión 3D en capas, contorno y brillo. Escala al ancho disponible. |
| `LcdPanel` | Display con tipografía de tema, resplandor, líneas de barrido opcionales. Toque: transcurrido/restante. |
| `ProgressSlider3D` | Riel hundido, relleno multicolor, perilla tipo engranaje. Toque o arrastre; accesible (setProgress). |
| `EqFader` | Fader vertical con escala, tapa 3D, doble toque = 0 dB, paso 0,5 dB. |
| `VisualizerView` | Lienzo a 30/60 FPS, solo en RESUMED. Toque: siguiente; deslizar: cambiar; mantener: pantalla completa. |

## Colores del transporte (Yellow Urban)
Anterior rojo · Play verde · Pausa amarillo · Stop naranja · Siguiente azul · Shuffle violeta · Repeat turquesa ·
Abrir rosa · Rew/FF tonos propios. Todos definidos por tema (`ButtonSpec.colors`) y mezclables en el editor.

## Tipografías (OFL / Apache 2.0)
Bungee (logo), Permanent Marker (edición/playlist), Share Tech Mono (LCD), Bangers (cómic), Pacifico (candy), Orbitron (tech).

## Temas
20 temas con carcasa, material/textura, botones, display, sliders, EQ, playlist, logo, paleta de visualizador y
tipografía propios. Cada tema tiene una textura distinta (prueba `MiscTest.twentyDistinctThemes`).

## Iconos
Icono adaptativo vectorial original ("KB" 3D rojo/azul sobre amarillo con barras de EQ y play) + monocromo (Android 13).

## Niveles gráficos
Bajo consumo (30 FPS, texturas a la mitad de densidad, sin sombras ambientales) · Equilibrado · Máxima calidad.
