# Inventario de hardware (medido por adb en este equipo, 2026-11-26)

| Campo | Valor |
|---|---|
| Modelo / SKU / codename | moto g(9) play · XT2083-1 · `guamp` |
| Android | 11 stock retail `RPXS31.Q2-58-17-7-3`, parche 2022-09-01, slot `_a` (A/B) |
| Bootloader | desbloqueado (`orange`, `flash.locked=0`); root Magisk (uid 0 verificado) |
| Pantalla | 720×1600 físico (720×1473 útil), 280 dpi, 60 Hz, **sana** (sin zonas negras, sin PIN) |
| CPU | 8 núcleos: cpu0-3 hasta 1,80 GHz, cpu4-7 hasta 2,02 GHz; governor `schedutil`; también disponibles conservative/ondemand/powersave/performance |
| GPU | Adreno 610 (`kgsl`, 320–950 MHz, governor `msm-adreno-tz`), OpenGL ES 3.2, driver GLES fecha 2020-12-29 |
| RAM | 3,7 GB; zram 2,6 GB (algoritmo lzo, swappiness 100) con ~600 MB en uso en reposo |
| Almacenamiento | eMMC `mmcblk0`, scheduler bfq, /data 50,6 GB (45 GB libres) |
| Batería | 5029 mAh a plena carga (diseño 5029), 22 ciclos, salud GOOD |
| Sensores | 41 entradas Android (acelerómetro/giroscopio LSM6DSO, luz/proximidad VCNL36866, gravedad/rotación virtuales, 2× capsense Motorola, etc.). Lista completa en la pantalla Sensores de la app |
| Wi-Fi | apagado en el momento del inventario (el Nodo Base queda accesible solo por USB/localhost) |
| Zonas térmicas | legibles desde una app: cpu-1-x-usr, gpu-usr, pm6125-tz (33–37 °C en reposo) |

## Accesible desde Android sin root vs. con permisos especiales
| Capacidad | Estado verificado |
|---|---|
| Frecuencias de CPU (`/sys/.../scaling_cur_freq`) | legible desde la app, sin root |
| Temperaturas térmicas | legibles desde la app, sin root |
| Presión de memoria PSI (`/proc/pressure/memory`) | **no** accesible desde la app (SELinux); sí por adb |
| Lista de procesos | no desde la app; sí por adb (`tools/baseline.sh`) |
| Sensores | sí (SensorManager) |
| Linterna | sí, sin permiso (CameraManager.setTorchMode) |
| Mandos | sí (KeyEvent/MotionEvent); **PENDIENTE** probar con un mando físico |
| DSP Hexagon (cdsp) | existe zona térmica `cdsp-hvx`; no hay interfaz pública para apps. No se usa. |
| Salida de vídeo USB-C | sin base documental de DP Alt Mode; no se asume. PENDIENTE probar físicamente |
| OTG, GPS en exterior, cámara/ISP, NFC, microSD | PENDIENTE (requieren hardware/entorno físico) |
