# Auditoría independiente de GIDS v0.1 (árbitro 2, 2026-11-27)

Un subagente independiente, sin ver mi puntuación, revisó las 5 capturas y el CSS/HTML. Evaluó **maquetas estáticas**; sin D-pad real, estados dinámicos ni panel físico. Sus ratios de contraste son estimaciones suyas (los míos, calculados con la fórmula WCAG, están en `GIDS.md`).

**Nota global: 77/100.** No es comparable de forma directa con el 80/100 que el árbitro 1 dio a B-ESTACION: eran maquetas distintas y más pequeñas, y este árbitro revisó más cosas, entre ellas escalado, código y coherencia.

| Pantalla | Orig. | Pers. | Jerar. | Leg. | Uso | Táctil/D-pad | Acces. | V/H | Efic. | Coher. |
|---|---|---|---|---|---|---|---|---|---|---|
| Home | 7 | 8 | 8 | 8 | 8 | 7 | 7 | 6 | 9 | 8 |
| Retro (horiz.) | 8 | 9 | 8 | 8 | 9 | 9 | 7 | 9 | 9 | 8 |
| IA | 6 | 7 | 7 | 8 | 7 | 6 | 7 | 6 | 9 | 7 |
| Diagnóstico | 7 | 7 | 9 | 8 | 8 | 6 | 7 | 6 | 9 | 8 |
| Leer / PAPEL | 8 | 8 | 8 | 9 | 8 | 7 | 8 | 6 | 9 | 7 |
| Sistema | 7 | 8 | 8 | 8 | 8 | 7 | 7 | 7 | 9 | 7,5 |

## Fallos que reconozco (verificados en las capturas o el CSS)
- Home: el icono de JUGAR es una cruz que se lee como «salud»; mezcla de inglés y español (Intelligence, Tools, Lab); ~100 dp vacíos bajo la rejilla; SISTEMA aparece dos veces.
- IA: el último grupo de acciones queda bajo la barra de entrada sin indicio de scroll; el icono de IA se parece a «compartir».
- Diagnóstico: «Memoria y carga» y «Batería y carga» son confusas; «BIEN» se distingue solo por color.
- Leer: portadas inferiores sin texto; etiqueta de autor de 11 px; la barra inferior en serif resulta pesada.
- Fuentes por debajo del mínimo declarado de 16 sp: 14 px en estado y etiquetas, 15 px en meta de lectura, 11 px en portadas. **Contradice el propio GIDS.**
- Objetivos dudosos: iconos de cabecera de 28 dp sin contenedor de 48 dp, estrella de favorito y «+» de Retro.
- Fuente 1,3×: se rompería el reloj de Home, la leyenda del mando de Retro (4 elementos en 800 dp), «BIEN + 4 de 4 sin avisos», los chips de Leer y la barra inferior.

## Correcciones prioritarias (pendientes, sin aplicar)
1. Diseñar y probar el modo 1,3× (alturas mínimas, rejilla de 1 columna).
2. Mando para JUGAR; rediseñar el icono de IA; no depender solo del color para estados.
3. Unificar idioma y nombres (Herramientas, Laboratorio); quitar SISTEMA duplicado.
4. Subir todo texto a ≥ 16 sp y poner un suelo en el CSS; arreglar portadas sin texto.
5. Rellenar el hueco de Home con algo útil, indicar scroll en IA y dar 48 dp a los iconos de cabecera.

## Pantallas que faltan para decidir
Buscar, Sistema/ajustes (con fuente), estado vacío y de error, ajustes de lectura, Home y Leer en horizontal, y foco D-pad en filas de varias pantallas.

## Estado
No se ha tocado la app. Las maquetas no se han corregido todavía para conservar lo evaluado. Esperan tu revisión antes de otra ronda o de cualquier implementación.
