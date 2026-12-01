#!/usr/bin/env bash
# captura de pantalla real del dispositivo: tools/shot.sh nombre
adb exec-out screencap -p > "$(dirname "$0")/../evidence/$1.png"
