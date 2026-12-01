# GUAMP INDUSTRIAL DESIGN SYSTEM (GIDS) v0.1 — borrador para revisión

Estado: **maquetas HTML estáticas**, sin implementar en la app. Prototipos y capturas en `gids/` (`capturas/*.png` a 2×, equivalen a 720×1600). Dirección: B-ESTACION como sistema (tema **NOCHE**) y PAPEL como tema especializado de **lectura**. No es un rediseño masivo: nada de esto está en el APK.

## Principios
1. **Un protagonista por pantalla**: una acción dominante («Continuar», «Jugar», «Detener»), el resto en filas separadas por filetes. Sin cuadrículas de tarjetas con borde ni sombra.
2. **Objeto, no terminal**: titulares condensados grandes, cifras como instrumento, iconos propios de trazo recto. Monoespaciada solo para datos que lo exigen (no se usa en las maquetas).
3. **Legible antes que bonito**: texto de apoyo ≥ 16 sp, cuerpo 18 sp, lectura 20 sp. Nada por debajo de 14 sp (solo metadatos no esenciales).
4. **Barato de dibujar**: colores planos, filetes de 1–2 dp, sin blur, sin sombras, sin degradados, sin animación permanente.
5. **Se maneja sin ver el color**: el foco se marca con inversión de color + contorno de 3 dp; el estado no depende solo del tono.

## Tokens
| Token | NOCHE | PAPEL (lectura) |
|---|---|---|
| fondo | `#0F100E` | `#EFE7D6` |
| texto | `#ECEAE0` (15,8:1) | `#1D1A14` (14,1:1) |
| texto tenue | `#B4B2A6` (9,0:1) | `#51493C` (7,2:1) |
| señal / acento | `#C8FF3D` (16,2:1) | `#A63A18` (5,3:1) |
| sobre señal | `#0F100E` (16,2:1) | `#FFFFFF` (6,5:1) |
| alerta | `#FF7A66` (7,5:1) | `#A63A18` |
| filete | `#2B2D27` / `#4A4D44` (2,2:1, solo decorativo) | `#CFC4AC` / `#8A7F6A` |
Contrastes calculados con la fórmula WCAG (script en la sesión de trabajo); los filetes y bordes de chip son decorativos, no portan información por sí solos.

- **Espaciado**: 4 · 8 · 12 · 16 · 24 · 32 · 48 dp.
- **Tipografía**: titular/cifras `sans-serif-condensed` (Roboto Condensed, presente en Android 11); cuerpo Roboto; PAPEL usa serif del sistema (Noto Serif). Escala: display 56–72, título 28, cuerpo 18, etiqueta 16 (MAYÚSCULAS, +6 % de tracking). Todo en `sp`.
- **Objetivos**: mínimo 48×48 dp (filas 56, botones 48, barra inferior 56). Separación mínima entre objetivos 8 dp.
- **Iconografía**: 24 dp, trazo 2, esquinas rectas, 22 glifos propios en `gids/icons.js` (leer, jugar, saber, oír, ia, lab, tools, sistema, buscar…). Los 8 módulos tienen glifo distinto; no se usa el destello genérico de «IA».

## Componentes
Fila (filete inferior, 56 dp) · Botón primario (relleno señal) y secundario (borde 2 dp) · Chip (borde, 48 dp) · Medidor lineal (8 dp, plano) · Barra inferior (3 destinos máximo, el activo invertido) · Cabecera con atrás · Leyenda de mando (A/B/X/Y) · Estado de foco · Bloque de contexto con riel de 4 dp (Intelligence) · Cifra de instrumento + etiqueta (Diagnóstico).

## Navegación
- **Táctil**: barra inferior de 3 destinos (Inicio · Buscar · Sistema); el resto, por el Home de 8 módulos. Atrás siempre arriba a la izquierda.
- **D-pad**: ↑↓ recorren filas; ←→ cambian de columna en rejillas; A activa; B vuelve; Y marca favorito; X abre opciones/perfil. El foco inicial es siempre la acción principal.
- **Horizontal**: dos paneles (ficha a la izquierda, lista a la derecha) como en Retro Station; el Home pasa a 4×2.
- **Fuente grande** (previsto, no probado en maqueta): las filas crecen en altura; los módulos del Home pasan a una columna.

## Accesibilidad (diseño; sin verificar en dispositivo)
- Cada fila tendrá `contentDescription` completa («Leer, 12 libros»), orden de foco lineal, sin trampas de foco.
- Información de estado con texto, no solo color. Sin parpadeos ni movimiento esencial.
- Pendiente de verificar con TalkBack y con fuente 1,3× en el dispositivo real.

## Contenido representativo de las maquetas
Leer: Don Quijote, Frankenstein, Ficciones (dominio público o ejemplos de portada, sin portadas reales). Retro Station: Anguna, Libbet & the Magic Floor, Tobu Tobu Girl, Micro Mages (homebrew; la licencia de cada uno debe comprobarse antes de incluirlos). Intelligence: pasaje de Don Quijote con acciones Copiar, A notas y Detener. Diagnóstico: cifras ilustrativas (no son lecturas reales).

## Límites
Son maquetas: sin estados dinámicos, sin medición de rendimiento real, y la fuente depende de la disponible en el navegador de captura (Roboto Condensed no está en Windows; se usó Arial Narrow como sustituta, así que el ancho real en Android será algo distinto). No se ha implementado nada en el APK.
