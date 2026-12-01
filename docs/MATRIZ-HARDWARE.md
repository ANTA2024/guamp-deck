# Matriz de capacidades de hardware — Moto G9 Play XT2083-1 (guamp, SM6115 "bengal")
Fuente: `sondas-hardware.txt` (2026-11-26), `bench/emu-gb-homebrew-gambatte.txt`, `bench/ai-qwen2.5-0.5b-q4km.txt`, `experimentos/EXP-001-swappiness.txt`.
Estados: DISPONIBLE (usado y medido) · EXPERIMENTAL (presente, sin beneficio demostrado) · INACCESIBLE (sin vía segura/autorizada) · SIN BENEFICIO (probado, no mejora).

| Capacidad | Estado | Evidencia / nota |
|---|---|---|
| CPU 8 núcleos ARMv8 (asimd, aes, sha, crc32) | DISPONIBLE | NEON (asimd) lo usa llama.cpp; sin dotprod/i8mm reportados |
| Afinidad de CPU (núcleos rápidos cpu4-7 vs pequeños) | SIN BENEFICIO como ajuste persistente | medido en `ai-qwen...txt` (configs A/B/C); se usa solo por ejecución, nada persistente |
| GPU Adreno 610, OpenGL ES (aep) | DISPONIBLE | usado por RetroArch/VLC; FPS medido por SurfaceFlinger |
| Vulkan 1.1 (+compute) | EXPERIMENTAL | presente (`vulkan.version=4198400`); sin backend llama.cpp verificado en Termux → GPU para IA NO usada |
| OpenCL | INACCESIBLE | sin lib verificable accesible a Termux; no se instalan drivers genéricos |
| Hexagon DSP / NNAPI | INACCESIBLE | sin ruta probada para el LLM; no se afirma aceleración |
| MediaCodec (decodificadores HW de vídeo) | DISPONIBLE | listado en Diagnóstico de la app; VLC reproduce |
| ISP / cámara (autofocus, flash, nivel full) | DETECTADO, sin probar | requiere prueba física (documento/cámara) |
| Sensores: acelerómetro, giroscopio, luz, proximidad, contador de pasos | DETECTADO; RESPONDE solo si se verifica con movimiento | pantalla "Sensores en vivo" distingue ambos; prueba física pendiente |
| GPS | DETECTADO, sin fix al aire libre | pendiente física |
| USB host/OTG, microSD | DETECTADO / sin probar | pendiente física |
| Bluetooth/mando | sin probar con mando real | navegación D-pad verificada por `input keyevent` |
| Linterna | DISPONIBLE | TorchCallback |
| zRAM/swappiness | SIN BENEFICIO | EXP-001: regla ≥10 % y IQR separados no cumplida |

## Actualización Fase III (2026-11-27) — sondas en `sondas-aceleracion.txt`, decisión por evidencia
| Tecnología | Hallazgo medido | Decisión |
|---|---|---|
| Vulkan | Adreno 610, apiVersion 1.1, driver 2149539840; `shaderFloat16=1`, **`storageBuffer16BitAccess=0`**, memoria compartida de cómputo 16 KB, subgrupo 64, `maxStorageBufferRange` 512 MB | **No se construye el backend Vulkan de llama.cpp**: sin acceso a buffers de 16 bits y con 16 KB de memoria compartida la ruta de cuantizados es poco probable que sea estable o más rápida que NEON; riesgo de cuelgue del driver. Se reevaluará solo con evidencia nueva |
| OpenGL ES | 3.2 (V@0502.0, 2020) | usado por RetroArch/VLC; sin acción |
| OpenCL | `libOpenCL.so` del vendor presente | el backend OpenCL de llama.cpp está afinado para Adreno 7xx; **no se prueba en 610** (sin kernels soportados) — documentado, no descartado definitivamente |
| Hexagon DSP / cDSP | `libcdsprpc.so`, `libhexagon_nn_stub.so` presentes; `/dev/adsprpc-smd` `crw-rw---- system:system` etiqueta `vendor_qdsp_device` | **INACCESIBLE para apps de terceros**: nodo restringido a `system` y las apps usan el dominio `untrusted_app`; además el DSP exige skeleton firmado. No se modifica SELinux ni permisos |
| NNAPI | sin dispositivos aceleradores listados por `dumpsys neuralnetworks` más allá de la referencia en CPU | sin runtime que ejecute llama.cpp; sin beneficio |
| NEON | Features `fp asimd aes pmull sha1 sha2 crc32`; **sin dotprod/i8mm** (A73+A53) | usado por llama.cpp (CPU); es el cuello real: 4 hilos en cpu4-7 → 17,1–18,2 t/s con Qwen2.5-0.5B Q4_K_M |
| MediaCodec | decodificadores HW de vídeo listados (Diagnóstico) | reproducción real en VLC verificada; comparación de CPU/temperatura por códec: pendiente |
