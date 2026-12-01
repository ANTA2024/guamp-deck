> **Nota (publicación open source):** este README es histórico y describe varias versiones; el estado vigente y sus límites están en `README.md`. Las cifras (37 KB, etc.) corresponden a v0.3.0. Las capturas completas no se publican (ver `docs/screenshots/`); las rutas `evidence/` de los documentos refieren al repositorio original. La aceptación física de rc5 está PENDIENTE.

> **Estado actual: v0.5.0-rc5 instalada** (firma de producción). Novedades: GUAMP Intelligence (docs/INTELLIGENCE.md), Prueba de hardware (TOOLS), Continuar/REABRIR honesto, importación atómica. Aprobación: PARCIAL (pendiente auditoría independiente y pruebas físicas, ver docs/PRUEBAS.md y docs/FIRMA.md). Las secciones inferiores describen versiones anteriores donde no se indique lo contrario.

# GUAMP//DECK

Launcher Android nativo (Java, sin dependencias) para un Moto G9 Play (`guamp`, XT2083-1, Android 11).
Seis módulos: **LEER · JUGAR · EXPLORAR · MEDIA · LAB · TOOLS**. Offline-first, sin anuncios ni rastreadores.

**Estado (v0.3.0): aprobación PARCIAL.** Es un lanzador de accesos con herramientas propias (diagnóstico, sensores, mando,
enfoque, notas, búsqueda), **no** un launcher completo: no tiene cajón de apps, widgets ni recientes (la búsqueda cubre las apps).
Lo probado en el equipo real figura como PASA en `docs/PRUEBAS.md`; lo que requiere hardware o uso físico está PENDIENTE.
Auditoría adversarial independiente: `docs/AUDITORIA.md` (v0.2.0: 56/100; defectos altos corregidos en v0.3.0, sin re-auditar).

## Medido en este equipo (misma métrica en ambos; `docs/medidas-v0.3.0.txt`)
| | GUAMP//DECK | Launcher Motorola |
|---|---|---|
| Memoria (PSS en portada) | 23,7–28,3 MB | 49,5 MB |
| Arranque en frío (am start -W, 5 muestras c/u) | 238–375 ms (variable entre tandas) | 630–676 ms |
| APK | 37 KB | — |

Las dos tandas de GUAMP difieren (224–237 ms en v0.2.0, 315–375 y 238–281 ms en v0.3.0): el equipo no estaba en las mismas condiciones. No se pretende precisión mejor que ±100 ms.

## Estructura
- `app/` código fuente (Java + recursos). Un solo APK, `minSdk 24`, `targetSdk 30`.
- `tools/build.sh` compila con aapt2 + javac + d8 + apksigner (sin Gradle). `tools/baseline.sh` mide el dispositivo por adb.
  `tools/tap.py` y `tools/shot.sh` automatizan la prueba sobre el teléfono. `tools/fdroid_pick.py` descarga APKs de F-Droid verificando SHA-256.
- `docs/` hardware, decisiones, pruebas, optimizaciones, LineageOS, recuperación, auditoría.
- `backup/` respaldo del Nodo Base (ignorado por git: contiene claves públicas/config).
- `apks/` APKs descargados y verificados por SHA-256 (10 archivos: incluye OsmAnd, descargado pero no instalado; ignorado por git). `lineage-oficial-20261123/` archivos oficiales descargados (NO flasheados).

## Compilar e instalar
```
bash tools/build.sh                         # -> out/guamp-deck.apk (firma debug local en keys/, ignorada por git)
adb install -r out/guamp-deck.apk
adb shell am start -n app.guamp.deck/.MainActivity
```
Requiere JDK 21 y Android SDK (platform 30, build-tools 35) en `$ANDROID_SDK` (variable `ANDROID_SDK` para cambiarlo).

## Seguridad y reversibilidad
- **No reemplaza el launcher.** El alias HOME (`.HomeAlias`) viene desactivado. Verificado: Home sigue siendo `com.motorola.launcher3`.
- Para usarlo como launcher: `adb shell su -c "pm enable app.guamp.deck/.HomeAlias"` y elegirlo al pulsar Home.
- Para volver: botón **ORIGINAL** (abre el otro launcher *una vez*; no cambia el predeterminado), o Ajustes ▸ Apps ▸ Apps predeterminadas ▸ Inicio, o
  `adb shell su -c "pm disable app.guamp.deck/.HomeAlias"`.
- Desinstalar: `adb uninstall app.guamp.deck`. Datos propios: solo `notes.txt`, preferencias de tema e informes en el directorio de la app.
- Permisos: `INTERNET` (solo para sondear `127.0.0.1:8022`, no contacta hosts remotos) y `VIBRATE`.
