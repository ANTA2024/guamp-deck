#!/usr/bin/env bash
# Verificacion de Intelligence con la APK instalada (un pase acotado): bind, 401, sin "null", DETENER, huerfanos. Log: docs/pruebas-intelligence-rc2.log
export MSYS_NO_PATHCONV=1; D="$(dirname "$0")"; L="$D/../docs/pruebas-intelligence-rc2.log"; E="$D/../evidence"; P="python -X utf8 -I $D/pick.py"
txt(){ adb shell uiautomator dump /sdcard/ui.xml >/dev/null; adb exec-out cat /sdcard/ui.xml | python -X utf8 -I -c "
import sys,re;x=sys.stdin.buffer.read().decode('utf8');t=re.findall(r'text=\"([^\"]*)\"',x);print([re.sub(r'\s+',' ',s.replace('&#10;',' '))[:140] for s in t if 'ESTADO' in s or 'cancelado' in s or 'null' in s.lower()[:30]])"; }
edit(){ python -X utf8 -I - <<'PY'
import re,subprocess,xml.etree.ElementTree as ET
subprocess.run(["adb","shell","uiautomator","dump","/sdcard/ui.xml"],capture_output=True,timeout=30)
x=subprocess.run(["adb","exec-out","cat","/sdcard/ui.xml"],capture_output=True,timeout=30).stdout.decode("utf-8","replace")
for n in ET.fromstring(x[x.index("<hierarchy"):]).iter("node"):
    if n.get("class")=="android.widget.EditText":
        l,t,r,b=map(int,re.findall(r"\d+",n.get("bounds"))); subprocess.run(["adb","shell","input","tap",str((l+r)//2),str((t+b)//2)],timeout=30); print("foco EditText",l,t); break
else: print("NO EditText")
PY
}
{ echo "== verificacion rc2 $(date +%T) $(adb shell dumpsys package app.guamp.deck | grep -m1 versionName | tr -d '\r')"
adb shell "input keyevent 224; input keyevent 82; input keyevent 3; am start -n app.guamp.deck/.MainActivity" >/dev/null 2>&1; sleep 2
timeout 30 bash "$D/tap.sh" "Termux · SSH" >/dev/null; sleep 2; timeout 30 bash "$D/tap.sh" "GUAMP Intelligence" >/dev/null; sleep 2
$P "CARGAR"; sleep 8; echo "estado: $(txt)"
PID=$(adb shell "ps -A -o PID,ARGS | grep '[l]ibllama' | awk '{print \$1}'" | tr -d '\r'); echo "pid motor: $PID"
echo "sockets en escucha del motor (ss):"; adb shell "ss -ltnp 2>/dev/null | grep -E 'libllama|$PID' ; ss -ltn | grep -E '127.0.0.1:[0-9]{5}'" | tr -d '\r'
PORT=$(adb shell "ss -ltn | grep -oE '127.0.0.1:[0-9]{5}' | head -1 | cut -d: -f2" | tr -d '\r'); echo "puerto: $PORT"
adb forward tcp:$PORT tcp:$PORT >/dev/null; echo "sin clave -> HTTP $(curl -s -m 5 -o /dev/null -w '%{http_code}' http://127.0.0.1:$PORT/v1/models)  | clave incorrecta -> HTTP $(curl -s -m 5 -o /dev/null -w '%{http_code}' -H 'Authorization: Bearer x' http://127.0.0.1:$PORT/v1/models)"; adb forward --remove tcp:$PORT
$P "MAX 256"; edit; adb shell "input text 'Cuenta%sdel%s1%sal%s300%ssepa%srando%scon%scomas.'; input keyevent 111"; sleep 1; $P "ENVIAR"; sleep 5
echo "CPU motor generando: $(adb shell "top -b -n1 -p $PID | tail -1" | tr -d '\r')"; $P "DETENER"; sleep 3
echo "tras DETENER: $(txt)"; echo "CPU motor tras DETENER: $(adb shell "top -b -n1 -p $PID | tail -1" | tr -d '\r')"; adb exec-out screencap -p > "$E/85-ai-cancelado.png"
echo "-- huerfanos: force-stop con el modelo cargado"; adb shell "am force-stop app.guamp.deck"; sleep 2; echo "motor tras force-stop: $(adb shell "ps -A -o PID,ARGS | grep -c '[l]ibllama'" | tr -d '\r') proceso(s)"
adb shell "am start -n app.guamp.deck/.MainActivity" >/dev/null 2>&1; sleep 3; echo "motor tras reabrir la app (barrido): $(adb shell "ps -A -o PID,ARGS | grep -c '[l]ibllama'" | tr -d '\r') proceso(s)"
} 2>&1 | tee -a "$L"
