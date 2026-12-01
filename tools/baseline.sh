#!/usr/bin/env bash
# GUAMP Performance Engine - linea base de SOLO LECTURA (salvo un archivo temporal de 256MB en /data/local/tmp para I/O).
# Uso: tools/baseline.sh <etiqueta>   -> escribe docs/baseline-<etiqueta>.txt
set -u
TAG="${1:-base}"
OUT="$(dirname "$0")/../docs/baseline-$TAG.txt"
S() { adb shell "$@" | tr -d '\r'; }
R() { adb shell "su -c '$*'" | tr -d '\r'; }
{
echo "# GUAMP baseline [$TAG] $(date -Iseconds)"
echo "## device"; S "getprop ro.product.model; getprop ro.build.version.release; getprop ro.build.version.security_patch"
echo "## cpu"
R 'for c in 0 1 2 3 4 5 6 7; do d=/sys/devices/system/cpu/cpu$c; [ -d $d ] && echo cpu$c online=$(cat $d/online 2>/dev/null) gov=$(cat $d/cpufreq/scaling_governor 2>/dev/null) cur=$(cat $d/cpufreq/scaling_cur_freq 2>/dev/null) min=$(cat $d/cpufreq/cpuinfo_min_freq 2>/dev/null) max=$(cat $d/cpufreq/cpuinfo_max_freq 2>/dev/null); done'
R 'cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_available_frequencies; cat /sys/devices/system/cpu/cpu4/cpufreq/scaling_available_frequencies; cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_available_governors'
echo "## gpu"; R 'cat /sys/class/kgsl/kgsl-3d0/gpu_model /sys/class/kgsl/kgsl-3d0/devfreq/available_frequencies /sys/class/kgsl/kgsl-3d0/devfreq/cur_freq /sys/class/kgsl/kgsl-3d0/devfreq/governor 2>&1'
S "dumpsys SurfaceFlinger | grep -E 'GLES|refresh-rate' | head -3"
S "getprop ro.hardware.vulkan; getprop ro.opengles.version"
echo "## memoria"; S "grep -E 'MemTotal|MemFree|MemAvailable|SwapTotal|SwapFree|Cached|Dirty' /proc/meminfo"
R 'cat /proc/swaps; cat /sys/block/zram0/disksize /sys/block/zram0/comp_algorithm 2>&1; cat /proc/sys/vm/swappiness; cat /proc/pressure/memory 2>&1'
S "dumpsys meminfo | grep -E 'Total RAM|Free RAM|Used RAM|Lost RAM|ZRAM'"
echo "## almacenamiento"; S "df -h /data /sdcard | head -3"
R 'cat /sys/block/mmcblk0/queue/scheduler; cat /sys/block/mmcblk0/queue/read_ahead_kb'
echo "## termico"
R 'for z in /sys/class/thermal/thermal_zone*; do echo $(cat $z/type) $(cat $z/temp); done' | head -40
echo "## bateria"; S "dumpsys battery | grep -E 'level|status|health|temperature|Charge counter|Max charging'"
echo "## procesos (top por RSS)"; S "ps -A -o PID,RSS,NAME | sort -k2 -n -r | head -15"
echo "## servicios 3ros / paquetes habilitados"; S "pm list packages -e | wc -l"
echo "## procesos vivos"; S "ps -A | wc -l"
echo "## I/O secuencial /data (256MB, dd)"
S "cd /data/local/tmp && sync && dd if=/dev/zero of=gd_io bs=1M count=256 conv=fsync 2>&1 | tail -1"
R 'echo 3 > /proc/sys/vm/drop_caches'
S "cd /data/local/tmp && dd if=gd_io of=/dev/null bs=1M 2>&1 | tail -1; rm -f gd_io"
echo "## tiempos de apertura en frio (am start -W, 3 muestras, ms TotalTime)"
for pkg_act in "com.android.settings/.Settings" "com.termux/.app.TermuxActivity" "com.android.settings/.Settings"; do
  S "am force-stop ${pkg_act%%/*}" >/dev/null
  t=$(S "am start -W -n $pkg_act" | grep -E 'TotalTime' | tr -d ' ')
  echo "$pkg_act $t"; S "input keyevent 3" >/dev/null; sleep 1
done
} > "$OUT" 2>&1
echo "escrito $OUT ($(wc -l < "$OUT") lineas)"
