# Seguridad — GUAMP//DECK v0.4.0
- **Parche Android 11: 2022-09-01** (`ro.build.version.security_patch`). Dispositivo sin parches desde hace >4 años: no exponer servicios a Internet; sshd (:8022) y ADB solo en red local/USB. Migrar de ROM NO está autorizado (ver LINEAGE.md). No confundir parche con rendimiento.
- La app solo declara INTERNET para sondear loopback:8022; no tiene ejecutor root ni acepta órdenes de red.
- MANAGE_EXTERNAL_STORAGE concedido por el usuario en Ajustes (necesario para biblioteca/Kiwix); FileProv no exportado, solo lectura.
- Backups del Nodo Base (`backup/`, incluyen claves/config SSH): ACL restringida solo al usuario your user (icacls), y en `.gitignore`.
- `testdata/` (datos de prueba, ZIM/GGUF) separado de archivos personales y fuera de git.
- Procedencia de APK: `apks-procedencia.txt` (10 APK con firma verificada con apksigner; F-Droid salvo Kiwix, Fossify, LocalSend con firma del desarrollador).
- Sin cambios de frecuencias, térmicas, voltajes ni SELinux. Perfiles = recomendaciones (abren ajustes del sistema).
- Nodo Base verificado tras la Fase II: sshd banner `SSH-2.0-OpenSSH_10.6`, `99sshd.sh` hash `c1341aaa327d776b`, HOME = launcher Motorola.
