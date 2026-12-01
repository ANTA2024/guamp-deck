# Limitación del rol HOME, inicio resiliente y estrategia modular hacia LineageOS

## 1. Limitación observada (stock, capa A)
- En un Moto G9 Play con Android 11, con GUAMP titular del rol HOME (`holders=app.guamp.deck`):
  - `force-stop` **no** quita el rol (se ve Motorola un instante; Inicio vuelve a GUAMP).
  - `am crash app.guamp.deck` **sí** dejó el rol vacío; entonces Inicio abre el selector del sistema (Moto / GUAMP; «Siempre»).
  - No se repitió; un crash real no se probó. No se sabe qué regla del sistema vacía el rol; solo se observó el efecto.
- Efecto de usuario: nunca se queda sin pantalla de inicio, pero puede ver el selector de Android.
- Mitigaciones ya hechas (0.6.0-os-a2): Modo Mantenimiento (mantener pulsado) que muestra si GUAMP es el inicio y ofrece restaurarlo con el diálogo oficial; guarda contra bucle (3 fallos en 2 min abre Mantenimiento); recuperación manual por Ajustes ▸ Apps predeterminadas.
- Límite de la guarda: depende del proceso de GUAMP. Si el proceso no llega a arrancar, no actúa.

## 2. Diseño para la ROM: inicio y mantenimiento que no dependan solo del proceso GUAMP
Idea: **separar «arranque/mantenimiento» de «experiencia»**, en dos componentes con firma de plataforma:
| Componente | Responsabilidad | Falla → |
|---|---|---|
| `GuampHome` (HOME, `priv-app`) | Pantalla de inicio y módulos | si cae, el sistema relanza; tras N fallos cede |
| `GuampSupervisor` (servicio del sistema, proceso propio mínimo) | Vigila a `GuampHome` (ProcessErrorStateInfo/ `ACTION_PACKAGE_*`/ contador de reinicios), mantiene el rol HOME vía overlay (`config_defaultHome` en RRO) y abre Mantenimiento tras 3 fallos | reinicio propio por `init` |
| `GuampMaintenance` (actividad aparte, otro proceso, sin dependencias) | Acceso a Ajustes, restaurar HOME, abrir Launcher de rescate, información de emergencia | no tiene estado que corromper |
- En la ROM el HOME se fija por **overlay** de producto (no por elección del usuario), así que un crash no lo borra como en stock.
- Se conserva siempre un **segundo HOME de rescate** del propio árbol (Launcher3 de Lineage) en el sistema, accesible solo desde `GuampMaintenance`.
- Llamadas de emergencia, accesibilidad y Ajustes no se ocultan en ningún modo.
- Nada de esto está implementado; es diseño. Hay que validarlo en una build real.

## 3. Estrategia modular de migración a LineageOS
Capas independientes, cada una con su propia prueba y su vuelta atrás:
1. **LineageOS oficial 24.0 sin modificar** (zip ya descargado y verificado; no flasheado). Valida hardware: panel/táctil Ilitek, Wi-Fi, Bluetooth, cámara, audio, sensores, NFC, SIM/VoLTE (sin SIM no se puede), mando, OTG.
2. **Capa GUAMP como APK de sistema**, instalada con zip aparte (sin compilar Android): HOME, aplicaciones esenciales, configuración inicial. Sirve para medir sin compilar.
3. **Branding sin código**: `bootanimation.zip`, fondos y sonidos, como RRO y archivos de producto.
4. **SystemUI y Settings por overlays (RRO)** primero; parches de fuente solo si un overlay no basta.
5. **Compilación propia** únicamente cuando (1)–(4) demuestren una ventaja que el zip oficial + capa no dé.
6. **Firma y actualizaciones**: claves propias de ROM (distintas de las del APK), OTA con `ota_from_target_files`, canal propio.
7. **Recuperación**: recovery oficial de Lineage + firmware stock Motorola RETLA RPXS31.Q2-58-17-7-3 (descargado; `unzip -t` sin errores; `dtbo` idéntico al del teléfono).

| Tema | Decisión provisional | Riesgo |
|---|---|---|
| Base | LineageOS oficial, no AOSP puro | nightly semanal, sin canal estable garantizado |
| Capa GUAMP | APK de sistema + overlays | permisos privilegiados requieren listas `privapp-permissions` |
| Branding | RRO + bootanimation | bajo |
| SystemUI/Settings | overlays; parches más tarde | medio (se rompen entre versiones) |
| Preinstaladas | `PRODUCT_PACKAGES`, retirada por configuración | licencias de cada app |
| Firma | claves nuevas, copia cifrada | pérdida de claves = sin OTA |
| Actualizaciones | OTA propia | mantenimiento continuo |
| Recuperación | Lineage recovery + stock Motorola | stock exige IMEI y borra datos |

## 4. Secuencia futura (plan, no autorización)
1) Respaldo verificado ✔ (falta restauración Linux). 2) Firmware de rescate disponible ✔ (sin probar Software Fix). 3) Compatibilidad física comprobada ✔ para este panel Ilitek (no hay incidencia conocida; no probado con 24.0). 4) Instalación oficial de LineageOS. 5) Validación de hardware. 6) Capa GUAMP. 7) Comparación frente a stock. 8) ROM propia solo si aporta ventajas demostrables.
**No hay autorización de flasheo.** Tampoco para relock del bootloader.
