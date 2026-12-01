> *Nota: las rutas `evidence/` citadas aquí pertenecen al repositorio de desarrollo y no se publican; hay 4 capturas en `docs/screenshots/`. / Paths under `evidence/` are not published; see `docs/screenshots/`.*

# Registro de pruebas (equipo real: moto g(9) play XT2083-1, Android 11; v0.2.0 y v0.3.0)

Método: ADB + capturas reales (`evidence/`) + `uiautomator` para tocar elementos por texto. Sin simulador.

| # | Prueba | Resultado | Evidencia |
|---|---|---|---|
| 1 | Compilación reproducible `tools/build.sh` → APK firmado 37 KB | PASA | `out/guamp-deck.apk` |
| 2 | Instalación y arranque sin crash (`logcat AndroidRuntime:E` vacío en todas las sesiones) | PASA | logcat |
| 3 | Portada vertical, tema noche (6 módulos, reloj, estado real BAT/RAM) | PASA | 01, 14 |
| 4 | Portada vertical y **horizontal** en tema lectura | PASA con defecto cosmético: franja negra del cutout en horizontal (visible en 05) | 04, 05 |
| 4b | Rotar dentro de un módulo y volver: la portada conserva el layout horizontal (corregido tras la auditoría) | PASA | 16 |
| 5 | Módulo TOOLS: estado ABRIR / NO INSTALADA calculado con PackageManager | PASA | 02 |
| 6 | Sensores: 41 sensores reales listados | PASA | evidence/ (captura de sensores de la sesión no guardada; repetir) |
| 7 | Diagnóstico: CPU MHz, RAM, zram, batería, almacenamiento, térmicas; E/S fuera del hilo UI y métrica de bloqueos (v0.3.0). La «fluidez» de v0.2.0 era solo el refresco de 60 Hz y se retiró | PASA | 15 |
| 8 | Estado del Nodo Base: conexión real a 127.0.0.1:8022 → `SSH-2.0-OpenSSH_10.6` | PASA | 07 |
| 9 | Nodo Base desde el PC (`adb forward` + lectura de cabecera SSH) tras instalar todo | PASA | consola |
| 10 | Lanzar KOReader desde LEER (intent real, `mResumedActivity` = KOReader) | PASA | 11 |
| 11 | Enfoque: cuenta atrás (24:56 a los 4 s), pausa | PASA | 12 |
| 12 | Notas: persisten tras `force-stop` y relanzar | PASA | consola |
| 13 | Búsqueda unificada abre apps/acciones | PARCIAL: abre resultados, pero mis toques ciegos iniciales abrieron una app ajena; no se re-verificó por texto |
| 14 | Home predeterminado sigue siendo `com.motorola.launcher3` tras instalar | PASA | consola |
| 15 | Alias HOME: enable → resuelve a GUAMP//DECK → disable → predeterminado intacto | PASA | consola |
| 16 | Arranque en frío ×5 (v0.2.0: 224–237 ms; v0.3.0: 315–375 y 238–281 ms; Launcher3: 630–676 ms) | PASA (medida, variable) | docs/medidas-v0.3.0.txt |
| 17 | Memoria en portada: v0.2.0 18,7 MB PSS (otro momento); v0.3.0 23,7–28,3 MB; Launcher3 49,5 MB | PASA (medida) | docs/medidas-v0.3.0.txt |
| 18 | Descargas verificadas por SHA-256: 9 APK + 7 archivos oficiales LineageOS | PASA | docs/LINEAGE.md |

## PENDIENTE (requiere interacción o hardware físico; no se da por aprobado)
- Mando Bluetooth real (pantalla de prueba solo verificada abierta, sin eventos).
- Flujo completo de lectura (abrir un EPUB/PDF real en KOReader), RetroArch/PPSSPP con juegos, perfiles gráficos por juego, FPS reales.
- Kiwix con archivo .zim, Organic Maps con mapa descargado, GPS en exterior, OTG, microSD, cámara, grabadora (app instalada, no ejecutada).
- Flycast (no instalada), audiolibros, streaming LAN, benchmarks de IA local en Termux, contenido «reciente» en LEER, marcadores/artículos guardados en EXPLORAR.
- Fluidez/consumo con el launcher como HOME durante horas; autonomía; temperatura sostenida; reinicios en 72 h.
- La bandera `KEEP_SCREEN_ON` del temporizador no se comprobó mientras corría (solo tras pausar: correctamente ausente).
- Accesibilidad con TalkBack, navegación por D-pad (foco visible implementado, no probado con teclado/mando).

## Limitaciones conocidas tras la auditoría
- Enfoque se pausa al salir de la pantalla (sin servicio/notificación): inútil mientras se lee en otra app.
- Cámara, Archivos y Brillo son atajos a apps/ajustes del sistema, no funciones propias (la UI lo dice ahora).
- La linterna no se resincroniza si otra app apaga el flash. `recreate()` por cambio de tema vuelve a la portada.
- Accesibilidad sin probar con TalkBack, fuente grande ni D-pad; textos de 10–11 sp.
- Medidas de arranque/PSS varían entre tandas; los logs están en `docs/medidas-v0.3.0.txt`.

## Fase II (v0.4.0) — resumen
Evidencia en `evidence/` (capturas 00–63) y `pruebas-v0.4.0.log`, `home-alias-prueba.log`. Verificado en el equipo: biblioteca READ + KOReader, RetroArch con homebrew, temporizador persistente con alarma real, fuente 1.5 y D-pad, HOME alias con reversión comprobada (HOME final = Motorola), Kiwix, VLC, IA local.
**Pruebas físicas PENDIENTES:** mando real, OTG, microSD, GPS al aire libre, sensores con movimiento, cámara/grabadora, autonomía y energía de IA, estabilidad 72 h, TalkBack. Pendientes de producto: perfiles por juego, Flycast, PPSSPP por URI, Kiwix reabre el último libro (evidencia 61 ambigua).

## Auditoría independiente v0.4.0 — 64/100 (suma real de categorías; el "72" del informe era inconsistente), aprobación PARCIAL (0 críticos, 4 mayores)
Correcciones: v0.4.1 no sobrescribe en la importación (sufijo numérico); contraseña del keystore parametrizable (`KS_PASS`); ACL de `keys/` restringida al usuario.
**Matices honestos (no corregidos aún):**
- Temporizador: la alarma natural fijada a las 23:49:08 NO quedó registrada como disparada; solo pasó la prueba con fin forzado a +30 s. Hay que repetirla con el proceso muerto.
- La prueba "Continuar reanuda el juego" terminó con error de tap.py (UTF-8): repetir.
- Mediciones de arranque/PSS son de v0.3.0 (`medidas-v0.3.0.txt`), no re-medidas en v0.4.x; las dos tandas difieren hasta 60 %. El jank de gfxinfo (2 frames) no es evidencia.
- La firma del keystore es de depuración local (clave en `keys/`, fuera de git, ACL restringida): quien la tenga puede firmar actualizaciones del launcher.

## Temporizador — vencimiento natural (v0.4.1, 2026-11-27) PASA
`docs/pruebas-timer-natural.log`: sesión de 5′ iniciada desde la UI, hora de vencimiento sin tocar (timer_end 00:32:00.321). Recreación de la actividad (`cmd uimode night yes/no`) con el temporizador corriendo: sigue `timer_running=true`. Luego HOME, pantalla apagada (Dozing), `am kill` (proceso terminado, NO force-stop): `dumpsys alarm` conserva la alarma RTC_WAKEUP. Al vencer: 1 sola notificación id=10, `timer_running=false`, `timer_rem=0`. Sin duplicados.
No probado aún: Doze profundo forzado, reinicio del dispositivo (no se reinicia por el Nodo Base) y force-stop (el sistema borra las alarmas por diseño; se restaura al abrir la app).

## v0.4.2 — Continuar/REABRIR y Kiwix (2026-11-27) PASA
- Kiwix con DOS ZIM (physics 50 MB, water 20 MB; sha256 del segundo verificado), arranque en frío de Kiwix en cada intento, orden water→physics→water: abre exactamente el ZIM pedido (`pruebas-kiwix-dos-zim.log`, evidence/70-*). El auto-reabrir del último libro NO ocurre cuando se pasa explícitamente el ZIM. Kiwix solo acepta `file://` (no content://): se mantiene, pero la relajación de StrictMode ahora dura solo el intent (se restaura en `finally`).
- Tarjeta de portada: texto honesto. LEER = «CONTINUAR» (la posición la restaura KOReader, comprobado: abre el libro correcto, evidence/71); JUGAR/EXPLORAR/MEDIA = «REABRIR» (abre el archivo; NO recupera partida ni posición). evidence/71–73.
- MEDIA reabre con el mismo reproductor preferido (antes caía en el selector del sistema).
- Contenido movido: la tarjeta desaparece; restaurado: reaparece. App deshabilitada (simula desinstalada, reversible): aviso «RetroArch no está instalado», sin cierre (evidence/74). Log: `pruebas-continuar.log`. Arnés `tools/cont-test.sh` (UTF-8).

## Incidente de automatización (2026-11-27) — bucles repetitivos
Síntoma observado en el teléfono: Ajustes se abría y cerraba repetidamente. Causa raíz (revisión estática): `tools/perf.py` incluía Ajustes en el lote (1 ronda de calentamiento + 10 arranques, en frío y en caliente, ×2 ejecuciones porque la primera falló con IndexError tras completar la fase fría y se relanzó entera sin guardar parciales), seguido de `exp-compile.py` (más arranques en frío). Sin timeouts en `subprocess`, sin tope de tiempo. `am start -W` sin TotalTime: con el launcher Motorola ya en primer plano (caso "caliente" tras HOME) no lanza nada ("Activity not started, its current task has been brought to the front") y no imprime TotalTime → ahora SIN DATOS. Corrección: Ajustes fuera del lote por defecto (`PERF_SETTINGS=1` lo reactiva), `timeout=30` por comando ADB y tope de 270 s por lote. EXP-002 interrumpido por el usuario, sin resultado; el filtro de compilación de GUAMP quedó verificado en `speed-profile` (original).

## Auditoría independiente v0.5.0-rc1 — 67/100 (22+14+14+10+7; suma verificada), PARCIAL, 0 críticos, 4 mayores
Informe: `docs/auditorias/AUD-2026-11-27-v0.5.0-rc1.md`. Mayores y estado: (1) DETENER no verificado → SIGUE ABIERTO (manual); (2) bug «null» → corregido en código y verificado sin «null» en rc2; (3) huérfanos del motor → barrido onCreate/onDestroy + verificado force-stop = 0 procesos; (4) micrófono: AudioRecord en try y sin PASA automático → corregido (sin prueba física). Pendientes de la auditoría: re-medir arranque/PSS en 0.5.x, TalkBack/D-pad en pantallas nuevas, corrida real de HwTest con capturas, 72 h.

## Fase IV — v0.5.0-rc4 (2026-11-27)
- DETENER: verificado a nivel de motor (ver INTELLIGENCE.md); UI pendiente manual.
- Segundo modelo Qwen2.5-1.5B-Instruct Q4_K_M: procedencia/licencia/hash verificados; comparación 8 tareas en `COMPARACION-MODELOS.md` (0.5B 5/8 y 17 t/s, 568 MB; 1.5B 6/8 y 6,9 t/s, 1211 MB; ambos estables).
- APPS (cajón con búsqueda, icono, tocar=abrir, mantener=info): 42 apps listadas, evidence/102 y sheet/11. Home pasa a 5 botones (3+2 / 2+2+1 con fuente grande).
- Compartir texto → Intelligence: probado con intent SEND.
- Perfil por juego (RetroArch): mantener pulsado el juego; el perfil se aplica (FPS en pantalla 60.15, evidence/104, `pruebas-perfil-juego.log`); autostate sin verificar; PPSSPP sin perfiles (configuración privada de PPSSPP). Flycast no se instala: sin contenido de prueba legal y el valor no justifica la investigación (decisión documentada). PPSSPP por URI sigue sin probar (sin ROM homebrew PSP).
- Hoja de contacto real: `evidence/sheet/hoja-vertical.png` (13 capturas del dispositivo, incluido tema Lectura) y `hoja-horizontal.png` (2 capturas horizontales de v0.3.0: en esta sesión no se logró rotar por ADB en 3 intentos → landscape de rc4 PENDIENTE de comprobar a mano). Revisadas: sin credenciales ni identificadores sensibles (Diagnóstico muestra modelo y parche, no el número de serie).
- HOME como launcher: `home-alias-prueba-rc4.log` → GUAMP en primer plano tras Home y Back+Home, reversión OK (Motorola por defecto).
- Tiempo de ejecución de lotes de esta fase: comparación de modelos 28 s + 69 s; sin bucles; procesos de prueba terminados.

## Reauditoría rc4 → 76/100 (25+17+15+11+8, suma verificada), PARCIAL, 1 mayor (corregido en rc5)
Informe y correcciones: `docs/auditorias/AUD-2026-11-27-v0.5.0-rc4.md`. rc5 instalada (`versionName=0.5.0-rc5`, firma de producción). No se hizo reauditoría de rc5 (máximo un ciclo adicional por sesión): las correcciones de rc5 se verificaron solo por compilación e instalación y captura de la pantalla Intelligence.
