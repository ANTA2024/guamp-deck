> *Nota: las rutas `evidence/` citadas aquí pertenecen al repositorio de desarrollo y no se publican; hay 4 capturas en `docs/screenshots/`. / Paths under `evidence/` are not published; see `docs/screenshots/`.*

# GUAMP//DECK v0.5.0-rc5 — guía breve de uso
## Qué es
Un launcher/consola personal para el Moto G9 Play. Portada con 6 módulos: **LEER** (EPUB/PDF/cómics, importar, favoritos), **JUGAR** (RetroArch/PPSSPP; mantén pulsado un juego para su perfil), **EXPLORAR** (Kiwix, marcadores), **MEDIA** (música/vídeo), **LAB** (GUAMP Intelligence, Termux, estado del Nodo Base), **TOOLS** (Prueba de hardware, diagnóstico, sensores, GPS, perfiles, enfoque). Abajo: **APPS** (todas tus apps, buscador), **BUSCAR**, **AJUSTES**, **ORIGINAL** (abre el launcher de Motorola), **LECTURA/NOCHE** (tema). La tarjeta superior dice CONTINUAR (lectura) o REABRIR (juego/vídeo/ZIM: abre el archivo, no recupera partida).
## GUAMP Intelligence (LAB)
Descarga de modelos: ninguna; usa `Android/data/app.guamp.deck/files/models/*.gguf` (0.5B y 1.5B ya copiados). CARGAR → elige acción (RESUMIR, MEJORAR…) → pega texto → ENVIAR; DETENER corta; se descarga solo al salir/20 s, a los 2 min de inactividad o con DESCARGAR. Compartir/seleccionar texto en otra app → «GUAMP//DECK» lo coloca en el campo (nunca se envía solo). Es un modelo pequeño: puede equivocarse (no uses para cálculo ni datos).
## Usarlo como launcher principal (manual, reversible)
GUAMP **no** es el launcher por defecto; el alias de pantalla de inicio está desactivado de fábrica.
1. Activar el alias (una vez, con root desde Termux en el propio teléfono): `su -c "pm enable app.guamp.deck/.HomeAlias"` (acepta el aviso de Magisk).
2. Ajustes → Apps → Apps predeterminadas → **App de inicio** → elige **GUAMP//DECK**. (Pulsar Inicio la primera vez también ofrece elegir «Solo una vez/Siempre».)
3. Botón Inicio: portada; Atrás en la portada no hace nada (no se cierra). Para ir al launcher de Motorola un momento: botón **ORIGINAL**.
## Volver a Motorola
- **Desde el teléfono (permanente):** Ajustes → Apps predeterminadas → App de inicio → **Launcher de Motorola** (`com.motorola.launcher3`). Opcional: `su -c "pm disable app.guamp.deck/.HomeAlias"` en Termux; con el alias desactivado Android vuelve solo a Motorola.
- **Desde el PC (rescate):** `tools/home-test.sh` activa y revierte con verificación; o a mano: `adb shell su -c "pm disable app.guamp.deck/.HomeAlias"` y `adb shell cmd package set-home-activity com.motorola.launcher3/com.android.launcher3.CustomizationPanelLauncher`.
- Si algo falla del todo: la app de Motorola nunca se deshabilitó ni se desinstaló.
## Pruebas físicas desde el propio teléfono
TOOLS → **Prueba de hardware**: cada tarjeta tiene PROBAR / PASA / FALLA y guarda nota y fecha. Pantalla (5 colores), Multitáctil (toca con varios dedos, sale el máximo), Altavoz (tono 2 s), Jack (conecta auriculares y PROBAR), Micrófono (permiso + hablar 3 s), Cámaras (abre la cámara), GPS (abre la pantalla GPS, al aire libre), Sensores (mueve/tapa), Bluetooth, Mando, OTG, microSD, Batería. La app solo anota lo medido: **tú decides PASA o FALLA**. Pruebas especiales (DETENER del chat, recuperar partida, compartir texto, TalkBack, horizontal): `docs/CHECKLIST-FISICA.md`.
## Dónde están las capturas y los datos
Capturas: `evidence/sheet/` (hoja-vertical.png = 13 pantallas reales; hoja-horizontal.png = 2 de v0.3.0) y `evidence/` (originales numeradas). Informes: `docs/auditorias/`, resultados `docs/PRUEBAS.md`, estado de seguridad `docs/SEGURIDAD.md`, firma `docs/FIRMA.md`. Copias: `backup/` (ACL solo tu usuario) y `..\guamp-signing\`.
