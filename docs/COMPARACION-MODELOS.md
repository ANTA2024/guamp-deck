# Comparación de modelos locales (motor empaquetado, mismas 8 tareas, temperatura 0, ctx 2048, 4 hilos en cpu4-7)
Datos crudos: `bench/modelos-0.5b.json`, `bench/modelos-1.5b.json`; harness `tools/model-compare.py` (lote < 5 min, con abortos por memoria/temperatura). Un solo pase por modelo (sin repeticiones): tendencia, no estadística.
## Procedencia
- Qwen2.5-0.5B-Instruct Q4_K_M · 468 MB · Apache-2.0 · sha256 `74a4da8c9fdbcd15…` (idéntico al original descargado en fase anterior).
- **Qwen2.5-1.5B-Instruct Q4_K_M** · 1,04 GiB (1 117 320 736 B) · repositorio oficial `Qwen/Qwen2.5-1.5B-Instruct-GGUF` (licencia Apache-2.0 según la ficha, no gated) · sha256 `6a1a2eb6d15622bf3c96857206351ba97e1af16c30d7a74ee38970e434e9407e` = el publicado por Hugging Face (LFS oid); copiado al teléfono con el mismo hash.
## Recursos
| | 0.5B | 1.5B |
|---|---|---|
| Carga | 3,4 s | 3,2 s |
| RAM pico del motor (RSS) | 568 MB | 1211 MB |
| Generación | 17,2–17,4 t/s | 6,8–6,9 t/s |
| 1er token (incluye prompt) | 0,8–2,6 s | 2,5–8,1 s |
| Batería | 30,3 → 31,3 °C | 30,7 → 32,3 °C |
| Estabilidad | `/health` OK tras las 8 tareas | `/health` OK; MemAvailable ≥ 1,9 GB, SwapFree 1,9 GB |
Con 3,9 GB de RAM totales, 1.5B cabe con ctx 2048 sin comprometer al sistema ni al Nodo Base (MemAvailable no bajó de ~1,9 GB), pero deja poco margen si hay muchas apps abiertas.
## Calidad (8 tareas; veredicto automático + revisión manual mía de las respuestas, ver json)
| Tarea | 0.5B | 1.5B |
|---|---|---|
| Comprensión | ✓ | ✓ |
| Resumen (1 frase) | ✓ (copia casi literal) | ✓ (parafrasea) |
| Seguir instrucción (3 frutas en MAYÚSCULAS) | ✗ («A, B, C»; el chequeo automático lo dio por bueno por formato: corregido a mano) | ✗ («Tropical, Manzana, Durazno») |
| Extracción a JSON | ✓ | ✓ |
| Corrección ortográfica | ✗ (respuesta en inglés y frase distinta) | ✓ con reservas (arregla «vamos/vez» pero cambia palabras) |
| Traducción ES→EN | ✓ | ✓ |
| Factual sencilla | ✓ | ✓ |
| Razonamiento (3−1+4) | ✗ («3») | ✗ («2», correcto 6) |
| **Total (revisión manual)** | **5/8** | **6/8** |
## Conclusión y decisión
- El 1.5B es **2,5× más lento y usa 2,1× más RAM** para ganar ~1 tarea de 8: mejora la corrección y el parafraseo, no el razonamiento aritmético ni la obediencia a formato estricto. Ambos fallan razonamiento básico → no usar para cálculo ni como fuente factual.
- **Predeterminado: 0.5B** (traducir, extraer, resumir corto: rápido, 568 MB). **1.5B disponible** con el selector de modelo de la pantalla (mejorar redacción, resúmenes): vale la pena cuando la latencia de 3–8 s no importa. No se descarga ningún otro modelo.
- Limitaciones: 8 tareas, 1 pase, temperatura 0, sin medir energía ni temperatura sostenida larga; las pruebas de «alucinación» son solo las preguntas factuales/aritméticas.
