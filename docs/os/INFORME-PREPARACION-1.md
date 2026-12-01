# GUAMP//DECK OS 1.0 — Informe de preparación n.º 1 (2026-11-27)

Rama: `os/guamp-deck-os-1.0` (desde `main`). Recuperación: tag `v0.5.0-rc5-recovery` (= `v0.5.0-rc5`).
Nada flasheado, formateado ni aprovisionado. Teléfono: solo lectura.

## 1. Arquitectura

**A. Validación sobre stock (sin borrar datos): GUAMP como HOME persistente.**
- Sin borrado: rol HOME (alias `HomeAlias` ya existente), fijado de pantalla opcional, modo mantenimiento = botón ORIGINAL ya existente.
- Requiere aprovisionamiento limpio: Device Owner (`dpm set-device-owner` exige equipo sin cuentas) y kiosco real con lock task. **No se hará** sin autorización; recomiendo no usarlo: HOME persistente basta para validar la experiencia.
- Límite honesto: en stock no se cambia la animación de arranque, SystemUI ni se preinstala con firma de plataforma. Inicio vuelve a GUAMP, pero barra de estado y ajustes siguen siendo de Motorola.

**B. ROM definitiva: capa `vendor/guamp` sobre LineageOS 24.0** (oficial y activa; nightly 2026-11-23 ya descargada y con hash verificado; kernel `android_kernel_motorola_sm6225` con merges del 2026-11-26).
- GUAMP//DECK como `priv-app`; HOME por defecto con overlay RRO (`config_defaultHome`).
- `bootanimation.zip` propia, fuentes y sonidos con `PRODUCT_COPY_FILES`.
- Overlays RRO de SystemUI (colores y `config_*`).
- Apps no deseadas fuera del `PRODUCT_PACKAGES`, no con eliminaciones sueltas.
- Configuración inicial personalizada y claves de firma propias, distintas de las del APK.
- OTA reproducible con `ota_from_target_files`.
- Se conservan kernel, blobs, SELinux enforcing, térmicas y estado del bootloader (desbloqueado, sin relock).
- Recuperación final: recovery de Lineage más firmware stock Motorola.

## 2. Compatibilidad panel/ROM

**Este equipo (sano, Nodo Base):** XT2083-1, `androidboot.hwrev=0xC000`, radio LATAM, ranura `_a`, bootloader desbloqueado (orange), particiones dinámicas, parche 2022-09-01.
- Panel por software: `msm_drm.dsi_display0=qcom,mdss_dsi_ili9882h_hlt_video`. Táctil: `ILITEK_TDDI_HLT`.
- **Es un panel Ilitek ili9882h, no Himax.** Los bootloops documentados afectan al Himax `hx83102d` (`hlt_hx83102d_video`).

**Evidencia** (leída con `gh`):
- LineageOS/issues #77 (cerrada). Reporta bootloop en builds posteriores al 4-may (23.2, 20260608). luk1337 dice que es duplicado de #12 si el panel es Himax. La autora original borró su cuenta, por eso #12 ya no es accesible.
- LineageOS/issues #169. La OTA hace bootloop y vuelve a la ranura anterior. Un comentario lo atribuye al driver Himax hx83102d. Un usuario con dos G9 Play confirma que cambia según el panel.
- Árbol de dispositivo: commits recientes del 2026-10-31 («Drop init.recovery.touch.rc»), 2026-09-08 (props por SKU) y 2026-11-12 (cámara). **No vi un fix explícito de Himax.**
- Kernel: 2026-11-07 «fix HBM backlight race with display disable». Atañe a la retroiluminación; no está demostrado que resuelva #12.

**Conclusión:**
- Para este panel Ilitek no hay incidencia conocida, pero tampoco hay prueba de que 24.0 arranque bien aquí.
- El **otro G9 (media pantalla negra)** necesita identificar su panel antes de cualquier flasheo.
- Mismo codename no equivale a build segura: la verificación del panel es puerta obligatoria.
- Recuperación conocida: stock Motorola con Rescue and Smart Assistant (borra datos, pide IMEI) y recovery/fastboot de Lineage.
- **Faltan** la imagen stock Motorola descargada y verificada, y un `boot` stock (hoy `boot_a` está parcheado con Magisk).

## 3. Capacidad de compilación del PC

| Recurso | Valor |
|---|---|
| CPU | AMD 8 núcleos / 16 hilos |
| RAM | **23,8 GB** (no 32) |
| SSD | 932 GB, C: con 478 GB libres |
| Otros | D: 256 GB libres y E: 150 GB libres (HDD antiguos) |
| Linux | **WSL no instalado** |

- Compilar LineageOS 24 pide unos 350–450 GB y 32 GB de RAM recomendados.
- Con 23,8 GB de RAM hay que usar swap/ZRAM, y será más lento.
- Veredicto: **posible pero ajustado**. Hace falta WSL2 con VHDX en C: y `.wslconfig` con memoria ~20 GB y swap 32 GB.
- Alternativa más ligera: aprovechar la ROM oficial y añadir solo un paquete de producto. No permite SystemUI propio.
- Sin mediciones reales hasta que autorices instalar WSL2 y descargar la fuente.

## 4. Nodo Base: estado real del respaldo

- `backup/` pesa **47 KB**. Contiene `service.d/99sshd.sh`, la config SSH, `authorized_keys`, `.termux/boot` y la lista de paquetes.
- Los 2 tar con hash registrado verifican OK.
- **No es un respaldo de datos.** En el teléfono hay Termux 1,2 GB, datos de GUAMP 1,5 GB (modelos), Kiwix 71 MB y libros 0,4 MB. `/data` usa 7,2 GB de 47 GB.
- Migrar borra `/data`: todo lo no copiado se perdería.
- **No se ha probado ninguna restauración.** Hasta pasar la prueba, no se declara «restaurable».

Plan no destructivo:
1. `tar` completo de `/data/data/com.termux` con root, y verificar con listado y hash. Incluye claves host SSH.
2. Extraer en una carpeta temporal del PC y comprobar enlaces simbólicos, permisos y propietarios.
3. Restauración real de ensayo en el otro G9, si arranca.

## 5. Direcciones creativas

Tres prototipos HTML (360×760) en `docs/os/prototipos/`; descripción y rúbrica en `DIRECCIONES.md`. Son originales y no usan marcas ni iconos ajenos. Arbitraje independiente pendiente de tu OK.

## 6. Plan por capas

| Capa | Entrega | Verificable con |
|---|---|---|
| L0 | Respaldo completo y prueba de restauración | hashes y restauración de ensayo |
| L1 | Sistema de diseño elegido (tokens, tipografía, iconos) | prototipos y capturas |
| L2 | Capa A: HOME persistente y rediseño sobre rc5 | las 20 pruebas físicas |
| L3 | Contenido inicial legal y selector de paquetes | manifiesto de licencias |
| L4 | WSL2 y `repo sync` parcial | medición de RAM y tiempo |
| L5 | `vendor/guamp` (overlays, bootanimation, preinstalados) | build de prueba |
| L6 | Flash de prueba en el equipo sano (**requiere autorización**) | recuperación ensayada antes |
| L7 | Optimización y auditorías técnica y visual independientes | informes |

## 7. Presupuesto de almacenamiento

| Concepto | Tamaño |
|---|---|
| Fuente LineageOS 24 | 150–180 GB |
| ccache | ~50 GB |
| `out/` | 100–150 GB |
| WSL VHDX y swap | ~32 GB |
| Respaldos | ~10 GB |
| Contenido inicial (libros, Kiwix, modelos) | 2–8 GB |
| **Total** | **≈ 350–450 GB** |

- Cabe en C: (478 GB) con holgura mínima. Respaldos y contenido irían a D:.
- En el teléfono quedan 40 GB libres de 47.
- Dependencias: WSL2 con Ubuntu 22.04, `repo`, JDK 17+, `python3`, `ccache`, `git-lfs`. El SDK/NDK ya está. Hay que generar una clave de firma de ROM nueva.

## 8. Rama

`os/guamp-deck-os-1.0` creada. rc5 sigue en `main` y en el tag `v0.5.0-rc5-recovery`. Esta entrega solo añade `docs/os/`.

## Decisiones que necesito de ti

1. ¿Autorizas instalar WSL2 y un `repo sync` parcial (~150 GB) para medir capacidad?
2. ¿Autorizas un respaldo completo de Termux y datos con root, hacia D:, solo leyendo del teléfono?
3. ¿Eliges dirección creativa tras ver los prototipos, o pido un árbitro independiente?
4. ¿Empiezo la capa A sobre el código de rc5, o esperas a las 20 pruebas físicas?
