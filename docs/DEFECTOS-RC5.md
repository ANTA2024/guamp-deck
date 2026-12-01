# Registro de defectos y pendientes de v0.5.0-rc5 (congelada; sin ronda de correcciones)
Última auditoría independiente: rc4 76/100 (parcial). rc5 corrige lo señalado pero **no tiene reauditoría**.
## Mayores / abiertos
1. **DETENER en la UI sin probar** (motor sí verificado). Manual: CHECKLIST-FISICA.md §7.
2. **Recuperar partida (autostate) sin verificar** en RetroArch (requiere salir por su menú).
3. **HwTest sin ninguna corrida real**; el mando, OTG, microSD, GPS al aire libre, cámaras, jack, micro, sensores con movimiento, energía y temperatura sostenida están PENDIENTES (físicas).
## Menores conocidos
- Arranque en frío +7 % (239→256 ms) y PSS +8 MB frente a 0.4.2, sin causa investigada; jank agregado inestable (el de desplazamiento es bueno).
- Orientación horizontal de rc5 sin capturas (no se pudo rotar por ADB; hay capturas de v0.3.0).
- Textos de 11–12 sp en varios botones; «TRADUCIR» queda parcialmente fuera de la fila de chips hasta desplazar (diseño con scroll horizontal).
- Contexto 2048 → ~2900 caracteres de texto por consulta; los textos compartidos largos solo avisan.
- El 0.5B alucina y falla aritmética; el 1.5B también (ver COMPARACION-MODELOS.md). Un solo pase, 8 tareas.
- PPSSPP: lanzar por URI sin probar (sin ROM PSP) y sin perfiles; Flycast no instalado (decisión).
- Kiwix solo admite file:// (StrictMode relajado solo durante el intent); MANAGE_EXTERNAL_STORAGE sigue siendo necesario (RetroArch/Kiwix necesitan rutas reales).
- La clave de depuración (contraseña «android») sigue en el linaje histórico de firma; la de producción depende de que respaldes su contraseña (docs/FIRMA.md).
- El hash del certificado de producción no fue contrastado por el auditor (sin apksigner en su entorno); sí lo verifiqué yo (c9d08ccf…).
- Parche de seguridad Android 2022-09-01: no exponer servicios a Internet.
- Evidencia: la captura 50-guamp-como-home.png de v0.3 está corrupta (re-capturada con exec-out en pruebas posteriores); 87 renombrada porque era Sensores.
## Fuera de alcance / no autorizado todavía
Flasheo/migración de ROM (LineageOS verificado solo en lectura), activar GUAMP como HOME permanente, más modelos, backends GPU/DSP.
