#!/usr/bin/env bash
# Capturas reales para la hoja de contacto (un pase, ~3 min). Restaura rotacion y tema al terminar. Salida: evidence/sheet/*.png
export MSYS_NO_PATHCONV=1; D="$(dirname "$0")"; O="$D/../evidence/sheet"; mkdir -p "$O"
cap(){ sleep 1.5; adb exec-out screencap -p > "$O/$1.png"; echo "cap $1"; }
home(){ adb shell "input keyevent 3; am start -n app.guamp.deck/.MainActivity" >/dev/null 2>&1; sleep 1.5; }
open(){ timeout 30 bash "$D/tap.sh" "$1" >/dev/null; }
adb shell "input keyevent 224; input keyevent 82"; home; cap 01-home
for s in "EPUB · PDF:02-leer" "Retro · PSP:03-jugar" "Web · Wikipedia:04-explorar" "Música · vídeo:05-media" "Termux · SSH:06-lab"; do home; open "${s%%:*}"; cap "${s##*:}"; done
home; open "Termux · SSH"; sleep 1; open "GUAMP Intelligence"; cap 07-intelligence
home; open "Diagnóstico · sensores"; cap 08-tools; open "Prueba de hardware"; cap 09-hwtest; adb shell "input keyevent 4"; sleep 1; open "Diagnóstico de rendimiento"; sleep 3; cap 10-diagnostico
home; open "APPS"; cap 11-apps
home; open "LECTURA"; cap 12-tema-lectura-home; open "EPUB · PDF"; cap 13-tema-lectura-leer; adb shell "input keyevent 4"; sleep 1; open "NOCHE"; sleep 1
adb shell "settings put system accelerometer_rotation 0; settings put system user_rotation 1"; sleep 2; home; cap 14-horizontal-home
open "EPUB · PDF"; cap 15-horizontal-leer; adb shell "input keyevent 4"; sleep 1; open "Retro · PSP"; cap 16-horizontal-jugar
adb shell "settings put system user_rotation 0; settings put system accelerometer_rotation 1"; sleep 1; home
echo "rotacion restaurada: $(adb shell 'settings get system accelerometer_rotation; settings get system user_rotation' | tr -d '\r' | tr '\n' ' ')"
