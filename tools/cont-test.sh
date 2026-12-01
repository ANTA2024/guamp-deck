#!/usr/bin/env bash
# Prueba de la tarjeta CONTINUAR/REABRIR por tipo. Uso: cont-test.sh <modulo> <texto-del-elemento> <paquete-esperado>
# UTF-8 seguro (tap.sh usa python -X utf8). Registra en docs/pruebas-continuar.log
export MSYS_NO_PATHCONV=1; D="$(dirname "$0")"; mod="$1"; item="$2"; pkg="$3"; L="$D/../docs/pruebas-continuar.log"
top(){ adb shell dumpsys activity activities | grep -m1 mResumedActivity | tr -d '\r'; }
home(){ adb shell "input keyevent 224; input keyevent 82; input keyevent 3; am force-stop $pkg" >/dev/null; sleep 1; adb shell am start -n app.guamp.deck/.MainActivity >/dev/null 2>&1; sleep 2; }
{ echo "== $mod / $item (esperado $pkg) $(date +%T)"
home; bash "$D/tap.sh" "$mod" | tail -1; sleep 2; bash "$D/tap.sh" "$item" | tail -1; sleep 6; echo "tras abrir: $(top)"
home; echo -n "tarjeta: "; adb shell uiautomator dump /sdcard/ui.xml >/dev/null; adb exec-out cat /sdcard/ui.xml | python -X utf8 -I -c "
import sys,re;x=sys.stdin.buffer.read().decode('utf8');print([t for t in re.findall(r'text=\"([^\"]+)\"',x) if '▸' in t])"
bash "$D/tap.sh" "▸" | tail -1; sleep 6; echo "tras tarjeta: $(top)"; } 2>&1 | tee -a "$L"
