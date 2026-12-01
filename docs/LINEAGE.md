# Evaluación de LineageOS para guamp XT2083-1 (NO se ha flasheado nada)

## Builds oficiales verificadas (API `download.lineageos.org/api/v2/devices/guamp/builds`, consultada 2026-11-26)
- Rama **24.0**, canal **nightly**, 3 builds retenidas: 2026-11-09, 2026-11-16, **2026-11-23** (cadencia semanal).
- Archivos de la 20261123 descargados en `lineage-oficial-20261123/` con **SHA-256 verificado contra la API**:
  zip firmado (1,11 GB), `boot.img`, `dtbo.img`, `recovery.img`, `vbmeta.img`, `super_empty.img`, `build-manifest.xml`.
- Una búsqueda web previa sugería 23.2 como última versión; la API oficial lo desmiente. Fuente primaria prevalece.

## Comparativa (solo lo comprobado; el resto queda PENDIENTE)
| Criterio | Stock Android 11 (medido) | LineageOS 24.0 |
|---|---|---|
| Seguridad | parche **2022-09-01** (más de 4 años) | rama activa, nightly semanal; nivel de parche PENDIENTE de leer en la build |
| Compatibilidad | cámara/DRM/telefonía originales | PENDIENTE: Widevine, banca, IMS/VoLTE, NFC por SKU |
| Consumo / rendimiento | línea base en `baseline-stock-antes.txt` | PENDIENTE (requiere instalar y medir con el mismo script) |
| Estabilidad | uso actual sin reinicios espontáneos observados (no hay medición de 72 h) | informes 2026 de bootloops en paneles Himax con 23.2 (según documento de investigación; no verificado por mí) |
| Reversibilidad | — | vuelta a stock solo con firmware Motorola; `/data` se borra al migrar |

## Veredicto
**La migración no está justificada todavía.** La única ventaja concreta y medida es el parche de seguridad de 2022; no hay medición de
mejora de rendimiento ni consumo. Para este equipo (Nodo Base con Termux/SSH/Magisk) migrar borraría `/data` y rompería el servicio.
Recomendación: seguir en stock + root, y si se quiere probar LineageOS, hacerlo en el **otro** G9 Play tras comprobar su pantalla/táctil.

## Procedimiento (preparado, NO ejecutar sin autorización)
La guía oficial vigente es la de `wiki.lineageos.org/devices/guamp/install/variant1/` (XT2083-1). Esta documentación **no copia sus comandos**:
hay que leerla en el momento del flasheo y seguirla literalmente. Precondiciones propias de este equipo que la guía exige o que le afectan:
1. Partir de firmware stock Android 11 con llamadas/SMS/VoLTE verificados (hoy no hay SIM: no verificable).
2. Este equipo tiene `boot_a` parcheado por Magisk: habría que restaurar el boot stock antes (hay imagen en `respaldo`/firmware de Motorola, no incluida aquí).
3. Verificar hashes (ya hecho para los archivos descargados) y detenerse ante cualquier error.
4. Respaldar `/data`: `backup/` contiene solo la config del Nodo Base, **no** datos de usuario.

## Re-verificación 2026-11-27 (solo lectura)
Página oficial `wiki.lineageos.org/devices/guamp/install/variant1/` guardada en `lineage-wiki-install-variant1.txt`. Requisitos: firmware de **Android 11** (el más reciente de esa versión), desbloquear bootloader, flashear `dtbo` y recovery propios, quitar cuentas Google (FRP), comprobar VoLTE/IMS en stock antes. **NO se migra ni se flashea**: no autorizado.
