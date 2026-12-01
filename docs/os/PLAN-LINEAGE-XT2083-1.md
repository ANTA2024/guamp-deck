# Plan de instalación de LineageOS oficial en XT2083-1 (panel Ilitek) — NO EJECUTADO

Fuentes: guía oficial `wiki.lineageos.org/devices/guamp/install/variant1/` (guardada en `docs/lineage-wiki-install-variant1.txt`; **hay que releerla en el momento de flashear y seguirla literalmente**) y API oficial de builds (`docs/lineage-guamp-builds.json`).
**Este documento no autoriza ni ejecuta nada. Punto de autorización: sección 7.**

## 1. Estado de requisitos
| Requisito (guía oficial) | Estado |
|---|---|
| Modelo exacto XT2083-1 | ✔ (`ro.boot.hardware.sku`) |
| Firmware stock Android 11, el último de esa versión | ✔ RPXS31.Q2-58-17-7-3 (parche 2022-09-01, es el firmware descargado; **no se ha comprobado que sea «el último» de A11 para RETLA**) |
| Bootloader desbloqueado | ✔ (`verifiedbootstate=orange`) |
| Quitar cuentas Google (FRP) | ✘ pendiente: hay apps de Google instaladas; comprobar que no hay cuenta antes de formatear |
| SMS/llamadas/VoLTE verificados en stock | ✘ **no verificable: sin SIM**. Riesgo: sin SIM no se puede provisionar IMS |
| Panel sin incidencia conocida | ✔ Ilitek ili9882h (las incidencias #77/#169 son del Himax hx83102d); **no probado con 24.0** |
| Build oficial verificada | ✔ `lineage-24.0-20261123-nightly-guamp-signed.zip`, sha256 `be710532…8161`, parche 2026-11-01, `sdk_level 37` |
| Archivos de apoyo (`dtbo.img`, `recovery.img`, `boot.img`, `vbmeta.img`, `super_empty.img`) | ✔ descargados y verificados contra la API |
| Firmware de rescate stock | ✔ `D:\GUAMP-RESPALDO\firmware` (RETLA; `unzip -t` OK; `dtbo` idéntico). **Falta** probar que Motorola Software Fix reconoce la unidad con bootloader desbloqueado (sin ejecutar Rescue) |
| `boot` stock para revertir Magisk | ✔ `boot.img` dentro del firmware (la partición real es de 96 MiB; no coincide byte a byte con `boot_a` por el parche de Magisk, sin demostrar) |
| Respaldo verificado y restauración probada | ◐ hashes 54/54 y cabeceras TAR analizadas; **restauración funcional NO probada**; verificación Linux bloqueada hasta reiniciar Windows |
| Segundo G9 identificado | ✘ opcional, pero recomendable como banco de pruebas del flasheo |

## 2. Secuencia (resumen; los comandos exactos se toman de la guía vigente)
1. Reforzar respaldo (sección 4) y exportar el certificado EFS (usuario).
2. Quitar cuentas Google; desactivar bloqueo de pantalla.
3. En bootloader: flashear `dtbo` y el `recovery` oficial de Lineage (`fastboot`); arrancar a recovery y comprobar que muestra el logo de LineageOS.
4. En recovery: **Format data / factory reset** (borra `/data` y la memoria interna: de aquí no hay vuelta sin el respaldo).
5. `adb sideload` del zip firmado; **no reiniciar al sistema** hasta terminar la guía.
6. Primer arranque, sin SIM ni cuenta; comprobar pantalla/táctil (Ilitek) **antes de nada más**.
7. Validar hardware (sección 5). Si falla el táctil o hay bootloop: volver a stock con el firmware de rescate.

## 3. Qué se pierde y cómo se restaura
- **Se borra**: `/data` completo, incluida la memoria interna (`/sdcard`: libros, Kiwix, modelos, perfiles), datos de apps, claves SSH host, Magisk.
- **Respaldo existente**: `data-com.termux.tar` (Termux completo), `sdcard.tar` (incluye modelos GGUF), tar de GUAMP, RetroArch, PPSSPP, Kiwix, KOReader y otros, 40 APK con versiones.
- **Termux sin root (propuesta reproducible)**: instalar el mismo APK (`com.termux`, F-Droid) y abrirlo una vez; copiar el tar a `/sdcard`; dentro de Termux extraer sobre `/data/data/com.termux/files` (el proceso es la propia app, así que los propietarios y el contexto SELinux salen correctos sin `chown` ni `restorecon`). Termux publica un método de copia/restauración equivalente (`tar` desde dentro de Termux), que es el que respeta SELinux. Los enlaces absolutos al prefijo de Termux (23) funcionan porque la ruta es la misma.
  - **Riesgos**: el prefijo `usr` es de una versión concreta de Termux; si Android 17 (`sdk_level 37`) bloquea ejecutar binarios de datos de apps, Termux 0.118 no arrancará. Verificar antes de depender de ello. **No se declara restaurable hasta probarlo en un equipo con Android compatible (el otro G9 o la propia Lineage).**
- **Nodo Base sin root**: `sshd` con **Termux:Boot** (ya existe `~/.termux/boot/99boot` en el respaldo). Hay que quitar la optimización de batería a Termux y Termux:Boot. Magisk (hoy ejecuta `99sshd.sh`) **no es necesario** si Termux:Boot basta; si se quiere root en Lineage hay que parchear su `boot.img` con Magisk (otro paso reversible con `boot` oficial).
- **GUAMP**: reinstalar el APK firmado (`out/guamp-deck.apk`, firma de producción con la cadena de rotación); datos privados mínimos (preferencias); modelos desde `sdcard.tar` a `Android/data/app.guamp.deck/files/models/` (en Android 11+ la escritura por ruta a `Android/data` de otra app está restringida: copiar con `adb push` o desde recovery). Conceder otra vez `MANAGE_EXTERNAL_STORAGE`.
- **Apps de terceros**: APK del respaldo en `apk/` (RetroArch, PPSSPP, Kiwix, KOReader, VLC, Auxio, LocalSend, Organic Maps…). Las de Google (Docs, Hojas, Wallet…) **no se restauran** (no hay GApps; instalar MindTheGapps solo si se desea y antes del primer arranque).
- **Datos personales**: nada fuera de `/sdcard`; inventario hecho (libros 0,4 MB, Kiwix 71 MB, perfiles 15 KB, capturas en la raíz).

## 4. Condiciones antes del flasheo (mínimas)
1. Certificado EFS exportado (o D: descifrado y copia portable verificada) por el usuario.
2. **Verificación Linux de los TAR** (WSL2 pendiente de reinicio real de Windows) y prueba de extracción de `data-com.termux.tar` en Linux.
3. Copia portable 7z con **sdcard.tar completo** (ya incluida) y una segunda ubicación física distinta de E: (la 7z hoy comparte disco con la copia sin cifrar).
4. Probar Termux en un entorno Android compatible (idealmente el otro G9).
5. Probar Software Fix en modo reconocimiento (sin ejecutar Rescue) o, al menos, tener el firmware y un procedimiento `fastboot` documentado.
6. Cargar el teléfono >60 % y tener cable de datos fiable.

## 5. Validación tras el primer arranque
Pantalla y táctil, Wi-Fi, Bluetooth (mando), audio (altavoz, auriculares), cámara trasera y frontal, GPS, sensores, OTG, microSD, USB-C, NFC, carga, vibración, sin SIM: modo avión estable. **SIM, llamadas, SMS y VoLTE no se pueden validar sin SIM.** Comparar consumo en reposo, RAM y temperatura con `docs/baseline-stock-antes.txt` usando el mismo script.

## 6. Qué puede integrar GUAMP en LineageOS **sin** recompilar Android
| Capacidad | ¿Sin ROM propia? | Cómo |
|---|---|---|
| GUAMP como HOME | ✔ | el usuario lo elige (rol HOME); la pérdida del rol tras un fallo grave se mitiga con Mantenimiento |
| Mantenimiento, diagnóstico, centro SYSTEM | ✔ | APIs públicas (ver `SYSTEM` más abajo) |
| Brillo, volumen, estado de red/Bluetooth, batería, almacenamiento, RAM | ✔ | `Settings.System` (con permiso de usuario WRITE_SETTINGS), `AudioManager`, `BatteryManager`, `StatFs` |
| Ajustes seguros (p. ej. escala de fuente, modo noche) | ◐ | `WRITE_SECURE_SETTINGS` se concede una vez por `adb pm grant` (permiso de desarrollo); sin root |
| Wi-Fi / datos | ◐ | desde Android 10 una app no puede conmutar Wi-Fi: usar los paneles `Settings.Panel` |
| Termux/SSH/Nodo Base | ✔ | Termux + Termux:Boot |
| Modelos, contenido, bibliotecas | ✔ | archivos y APK |
| Animación de arranque propia | ◐ | módulo Magisk (sistema-less) o ROM propia |
| Overlays de SystemUI/Settings (colores, `config_*`) | ◐ | RRO instalable en `/product/overlay`: en Lineage estándar solo por Magisk; firmado por la plataforma si se compila |
| HOME fijado por producto, no por elección del usuario | ✘ | requiere `config_defaultHome` en overlay del sistema → **ROM propia** o Magisk |
| Eliminar apps preinstaladas de Lineage | ◐ | `pm uninstall --user 0` (reversible) o exclusión en la compilación |
| Servicio supervisor con permisos de sistema (`GuampSupervisor`) | ✘ | requiere firma de plataforma → **ROM propia** |
| Firma propia y OTA propia | ✘ | **ROM propia** |
| Quitar/personalizar Ajustes, barra de estado y panel rápido | ✘ | parches de fuente → **ROM propia** |

**Conclusión**: se puede llegar a un dispositivo «casi dedicado» con LineageOS oficial + GUAMP + Termux/Termux:Boot + (opcional) Magisk. La ROM propia solo se justifica para HOME fijo por producto, supervisor privilegiado, SystemUI/Settings propios y OTA firmada por nosotros.

## 7. Punto de autorización
**No se flashea ni se formatea sin una autorización específica del usuario que mencione estas cuatro cosas:** (a) que `/data` y la memoria interna se borrarán, (b) que la restauración de Termux aún no está probada, (c) que no se pueden validar llamadas/VoLTE sin SIM, (d) que hay un firmware de rescate pero Software Fix no está probado. Recomendación: **hacer primero el ensayo en el otro G9**, tras identificar su panel.
