# Registro de optimizaciones

**Aplicadas al sistema: ninguna.** Regla: no se toca configuración sin mejora medible y reversible.

## Candidatas (no aplicadas) a partir de `baseline-stock-antes.txt`
| Candidata | Evidencia en la línea base | Reversión | Riesgo |
|---|---|---|---|
| Desactivar para user 0 apps de Google residentes (Maps, Mensajes, Fotos, Gmail, Subscriptions…) | ~1,2 GB RSS sumado entre las 6 mayores; 676 procesos, 318 paquetes habilitados | `pm enable-user` | puede romper flujos que el usuario use; requiere su decisión |
| Reducir `swappiness` (100 → 60) | zram 2,6 GB lzo con ~600 MB usados en reposo; PSI memoria `some avg60=0.04` (sin presión) | `echo 100 > /proc/sys/vm/swappiness` | sin presión actual: probable mejora nula |
| Usar GUAMP//DECK como launcher en vez del de Motorola | 18,7 MB PSS vs ~123 MB RSS; 224–237 ms | desactivar alias / botón ORIGINAL | bajo |

Prohibido y no realizado: overclock, undervolt, desactivar protección térmica, SELinux, cambios de kernel.

## Pendiente de medir
Fluidez con el launcher como HOME durante uso real, autonomía nocturna, rendimiento sostenido bajo carga, tiempos de apertura de apps tras instalar el launcher.

## Fase II (v0.4.0)
- EXP-001 swappiness (A/B/A, n=10, mediana+IQR): no cumple la regla ≥10 % con IQR separados → sin cambio persistente (`experimentos/EXP-001-swappiness.txt`).
- Perfiles READ/PLAY/MEDIA/LAB/ECO/DEFAULT: solo recomendaciones; ninguno demostró mejora medible.
- Auditoría de reposo con PSS (no RSS agregado): `idle-audit.txt`.
- Emulación (Game Boy homebrew, gambatte): `bench/emu-gb-homebrew-gambatte.txt`. IA local Qwen2.5-0.5B Q4_K_M: `bench/ai-qwen2.5-0.5b-q4km.txt` (tokens/s, memoria pico, temperatura; energía NO medida con USB conectado).
- Capacidades de hardware: `MATRIZ-HARDWARE.md`.

## Bloque 1 (v0.4.2, 2026-11-27) — medición acotada (115 s) `bench/perf2-parcial.json`, `bench/perf-v0.4.2-run1.txt`
- PSS GUAMP: 19,8 MB al arrancar; 42,7–43,5 MB tras visitar cada módulo (LEER 43,2 · JUGAR 43,0 · EXPLORAR 42,8 · MEDIA 42,8 · LAB 42,7 · TOOLS 43,5), 43,3 MB al final: **sin crecimiento acumulado** tras navegar por todos los módulos. (Launcher Motorola: 49,5 MB en v0.3.0, otra sesión: no comparable en rigor.)
- Fluidez con 1109 frames reales: 28 janky (2,52 %), p50 5 ms, p90 10 ms, p95 12 ms, p99 20 ms.
- Arranque en frío GUAMP (n=10, intercalado): mediana 239 ms, IQR 236–244, rango 230–252. Motorola 76 ms no comparable (proceso persistente). Discrepancia con 315–375 ms de v0.3.0 sin explicar (EXP-002 no se repite).
- CPU en reposo 0 %, wakelocks propios 0, temperatura de batería 31,3 °C antes y después (carga de UI ligera: no es prueba térmica de carga sostenida; eso se mide en IA/emulación).
- Sin medir: indexación de bibliotecas grandes y coste de portadas (SIN DATOS: sin corpus grande).

## Re-medición v0.5.0-rc4 (Fase IV, 2026-11-27; `bench/perf-v0.5.0-rc4.txt`, `perf2-v0.5.0-rc4.json`, `jank-por-pantalla-rc4.txt`) frente a v0.4.2
| Métrica | v0.4.2 | rc4 | Lectura |
|---|---|---|---|
| Arranque en frío GUAMP (mediana, IQR) | 239 ms [236–244] n=10 | 256 ms [251–262] n=8 | +7 %, IQR separados: ligera regresión real (más código: Apps, Intelligence, HwTest). Motorola 76 ms (no comparable, proceso persistente) |
| Arranque en caliente GUAMP | 89 ms | 83 ms [75–87] | sin cambio apreciable |
| PSS al arrancar / tras recorrer módulos | 19,8 / 43,0–43,5 MB | 27,8 / 50,5–51,4 MB | **+7–8 MB**; sin crecimiento al recorrer módulos (50,7→51,1). Causa NO investigada (hipótesis: APK 8 MB con el motor y más clases mapeadas) |
| Fluidez agregada (perf2) | 2,52 % janky de 1109 | 16,67 % de 1134, p90 18 ms | **No comparable/inestable**: incluye 1 frame lento al entrar en cada módulo y volcados de uiautomator durante la medida |
| Fluidez al desplazarse (por pantalla) | — | LEER 0,37 % de 1630 frames (p99 13 ms); APPS 0,44 % de 1592 (p99 15 ms) | **Métrica representativa**: el desplazamiento es fluido |
| Entrada en módulo | — | 1 frame lento de 2–3 (construcción de la vista) | esperado |
| Wakelocks propios / CPU en reposo | 0 / 0 % | 0 / SIN DATOS | — |
| Motor IA (0.5B) | 17,1 t/s, 553 MB | 17,2–17,4 t/s, 568 MB (RSS pico en 8 tareas) | estable; 1.5B: 6,9 t/s, 1211 MB |
Resultado de A/B no realizado: no se repite EXP-002. Discrepancia de jank agregado entre versiones: sin explicar; la conclusión sólida es el jank por desplazamiento.
