#!/usr/bin/env bash
# Prueba REVERSIBLE de GUAMP//DECK como launcher HOME.
#   1) ensayo de la reversion (sin cambiar nada)  2) activar alias + fijar HOME  3) pulsar Home y comprobar  4) REVERTIR y verificar
# Solo adb. El launcher de Motorola no se deshabilita ni se desinstala en ningun momento.
set -u
export MSYS_NO_PATHCONV=1
MOTO="com.motorola.launcher3/com.android.launcher3.CustomizationPanelLauncher"
GUAMP="app.guamp.deck/.HomeAlias"
home() { adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1 | tr -d '\r'; }
resumed() { adb shell dumpsys activity activities | grep -m1 mResumedActivity | sed 's/.*u0 //; s/ t[0-9]*}//' | tr -d '\r'; }
rollback() {
  adb shell su -c "pm disable $GUAMP" >/dev/null
  adb shell cmd package set-home-activity "$MOTO" >/dev/null
  adb shell input keyevent 3; sleep 2
}
echo "== estado inicial: HOME=$(home)"
echo "== 1) ensayo de reversion (sin cambios reales)"; rollback; echo "HOME tras ensayo=$(home)  alias=$(adb shell pm list packages >/dev/null; adb shell dumpsys package app.guamp.deck | grep -c 'HomeAlias.*enabled=0\|HomeAlias')"
[ "$(home)" = "$MOTO" ] || { echo "FALLO: el ensayo de reversion no deja Motorola como HOME. ABORTO."; exit 1; }
echo "== 2) activar alias y fijar GUAMP como HOME"
adb shell su -c "pm enable $GUAMP" >/dev/null
adb shell cmd package set-home-activity "$GUAMP" >/dev/null
sleep 1; echo "HOME=$(home)"
echo "== 3) pulsar Home"
adb shell input keyevent 3; sleep 2; echo "en primer plano: $(resumed)"
adb shell input keyevent 4; adb shell input keyevent 3; sleep 1; echo "tras Back+Home: $(resumed)"
adb exec-out screencap -p > "$(dirname "$0")/../evidence/50-guamp-como-home.png"
echo "== 4) REVERTIR"
rollback
echo "HOME final=$(home)  en primer plano=$(resumed)"
[ "$(home)" = "$MOTO" ] && echo "REVERSION OK: Motorola es el HOME predeterminado" || { echo "REVERSION FALLIDA"; exit 2; }
