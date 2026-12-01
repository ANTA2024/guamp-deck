# Instalación, desinstalación y recuperación

## Instalar
`adb install -r out/guamp-deck.apk` → aparece como icono GUAMP//DECK. El launcher original sigue siendo el predeterminado.

## Usar como launcher (opcional, reversible)
1. `adb shell su -c "pm enable app.guamp.deck/.HomeAlias"`
2. Pulsar Home ▸ elegir GUAMP//DECK ▸ «Solo una vez» durante la fase de pruebas.

## Volver al original (de más suave a más fuerte)
1. Botón **ORIGINAL** de la portada.
2. Ajustes ▸ Apps ▸ Apps predeterminadas ▸ App de inicio ▸ Moto/Launcher3.
3. `adb shell su -c "pm disable app.guamp.deck/.HomeAlias"` (quita GUAMP//DECK de las opciones de Home).
4. `adb uninstall app.guamp.deck`.
5. Si la UI quedara inutilizable: `adb shell pm clear app.guamp.deck`, o arrancar en modo seguro (mantener Apagar ▸ Modo seguro).

## Nodo Base (Termux/SSH)
Respaldo local en `backup/` (config + `service.d/99sshd.sh`, hashes en `SHA256SUMS.txt`). Si se perdiera el servicio:
restaurar `/data/adb/service.d/99sshd.sh` (755, root) y reiniciar. Comprobación: GUAMP//DECK ▸ LAB ▸ Estado del Nodo Base, o
`adb forward tcp:18022 tcp:8022` y leer la cabecera `SSH-2.0-OpenSSH_*`. Ver memoria `g9play-nodobase-root` para las trampas conocidas.

## Rescate del sistema (no ejecutado)
Firmware stock de Motorola mediante Rescue and Smart Assistant (Software Fix) si el equipo no arranca; requiere el IMEI del equipo y **borra datos**.
