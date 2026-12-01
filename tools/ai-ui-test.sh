#!/usr/bin/env bash
# Prueba UI de GUAMP Intelligence (un solo pase, con topes). Salida: docs/pruebas-intelligence.log + capturas evidence/8x
export MSYS_NO_PATHCONV=1; D="$(dirname "$0")"; L="$D/../docs/pruebas-intelligence.log"; E="$D/../evidence"
st(){ adb shell uiautomator dump /sdcard/ui.xml >/dev/null; adb exec-out cat /sdcard/ui.xml | python -X utf8 -I -c "
import sys,re;x=sys.stdin.buffer.read().decode('utf8');m=re.search(r'ESTADO\s+(\w+)[^\"]*',x);v=re.search(r'VELOC\.\s+([^\"&]*)',x);print((m.group(0) if m else 'sin-estado').replace('&#10;',' | '),'||',v.group(1) if v else '')"; }
waitfor(){ for i in $(seq 1 $2); do sleep 3; S=$(st); case "$S" in *$1*) echo "$S"; return 0;; esac; done; echo "TIMEOUT esperando $1: $S"; return 1; }
{ echo "== $(date +%T) prueba Intelligence"
adb shell "input keyevent 224; input keyevent 82; input keyevent 3; am start -n app.guamp.deck/.MainActivity" >/dev/null 2>&1; sleep 2
timeout 30 bash "$D/tap.sh" "Termux · SSH" | tail -1; sleep 2; timeout 30 bash "$D/tap.sh" "GUAMP Intelligence" | tail -1; sleep 2
timeout 30 bash "$D/tap.sh" "CARGAR" | tail -1; waitfor LISTO 20
adb exec-out screencap -p > "$E/81-ai-listo.png"
adb shell "input tap 360 930; input text 'Hola.%sExplica%sen%sdos%sfrases%sque%ses%sun%sagujero%snegro.'"; sleep 1
timeout 30 bash "$D/tap.sh" "ENVIAR" | tail -1; sleep 8; echo "durante: $(st)"; adb exec-out screencap -p > "$E/82-ai-generando.png"
waitfor "LISTO" 25; adb exec-out screencap -p > "$E/83-ai-respuesta.png"
echo "proceso motor: $(adb shell "ps -A -o PID,USER,RSS,ARGS | grep '[l]ibllama' | cut -c1-90" | tr -d '\r')"
} 2>&1 | tee -a "$L"
