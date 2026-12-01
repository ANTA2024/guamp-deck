# Comprobaciones físicas que debes hacer (v0.5.0-rc4)
Todas desde TOOLS → Prueba de hardware salvo indicación. Marca PASA/FALLA y añade nota.
1. **Pantalla y multitáctil** (PROBAR; mira colores y toca con 3–5 dedos).
2. **Altavoz y jack** (PROBAR; oye el tono; con auriculares con cable, otra vez).
3. **Micrófono** (PROBAR, concede el permiso, habla 3 s).
4. **Cámaras** (PROBAR; comprueba enfoque, flash y frontal en la app de cámara).
5. **GPS** al aire libre (1–3 min hasta fijar) y **Sensores** moviendo/girando/tapando el teléfono (nota: no hay brújula ni barómetro).
6. **Mando** Bluetooth/USB, **OTG** (pendrive) y **microSD** (si tienes).
7. **DETENER del chat**: LAB → GUAMP Intelligence → CARGAR → pide «Escribe un relato largo de 500 palabras» → pulsa DETENER a mitad: debe aparecer «[cancelado]» y no seguir saliendo texto.
8. **Partida recuperada**: JUGAR → mantén pulsado un juego → activa «Recuperar partida automáticamente» → juega → sal desde el MENÚ de RetroArch (Salir, no «Atrás») → vuelve a abrir: debe continuar donde lo dejaste.
9. **Compartir texto**: en otra app selecciona texto → Compartir/«GUAMP//DECK» → debe abrirse Intelligence con el texto en el campo.
10. **TalkBack** y fuente grande en Home, APPS, Intelligence y Prueba de hardware.
11. **Uso como launcher** unos días: `tools/home-test.sh` lo activa y lo revierte; fuera de la prueba, Motorola sigue por defecto. Para quedarte con GUAMP hay que habilitar el alias y elegirlo en Ajustes (no se hace sin tu orden).
12. **Guardar la contraseña de la firma**: `powershell -File tools/sign-pass.ps1 -Show` → gestor de contraseñas.
