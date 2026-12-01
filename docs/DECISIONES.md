# Decisiones técnicas

1. **Launcher en Java con SDK puro, sin AndroidX/Kotlin.** Evidencia: APK 37 KB, 18,7 MB PSS, arranque 224–237 ms.
   Una pila Kotlin+AndroidX añade runtime y dexing sin aportar nada a una UI de cuatro pantallas dibujadas a mano.
   Coste: más verbosidad. Revisable si el proyecto crece (Compose no se evalúa: peso y 4 GB de RAM).
2. **Build sin Gradle** (`tools/build.sh`): reproducible, 10 s, sin descargas de dependencias. D8 de build-tools 34 (8.2.2) falla con clases
   compiladas por JDK 21 (`MethodParameters` con nombre nulo); se usa build-tools 35 (D8 8.6.2).
3. **Alias HOME desactivado por defecto.** Instalar un segundo HOME puede invalidar el predeterminado; el alias evita tocar el flujo del usuario.
4. **Acciones verificadas, no asumidas.** Cada fila consulta PackageManager al mostrarse (`ABRIR` / `NO INSTALADA`). Nada se muestra como funcional si no resuelve.
5. **Un solo acento por tema** (lima en noche, óxido en lectura), tipografía del sistema, sin blur ni animaciones continuas, foco visible para mando/D-pad.
6. **Apps de terceros desde F-Droid con SHA-256 del índice oficial** (KOReader 2026.07.1, RetroArch 1.22.2, PPSSPP 1.19.3, VLC 3.7.2,
   Auxio 4.1.5, LocalSend 1.18.2, Organic Maps 2026.11.11, Fossify Voice Recorder 1.7.5) y Kiwix 4.0.1 desde GitHub (digest verificado).
   Nota: F-Droid ofrece PPSSPP 1.19.3, no la 1.20.4 citada en el documento de investigación; se usa la verificable.
   Flycast no está en F-Droid: queda PENDIENTE (release de GitHub).
7. **INTERNET solo para `127.0.0.1:8022`.** Permiso declarado y documentado; si se prefiere cero permisos de red, sustituir la sonda por un `ss` vía Termux.
8. **No se aplicó ninguna optimización del sistema** (ver OPTIMIZACIONES.md): sin una mejora medible demostrable no se toca configuración.
