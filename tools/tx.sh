#!/usr/bin/env bash
# Ejecuta un comando como usuario de Termux (sin root efectivo): tools/tx.sh "<comando>"
# Patron verificado en el Nodo Base: su -g <uid> -G 3003 <uid> (3003 = inet). El prefijo ~/ai es aislado (no toca dpkg).
export MSYS_NO_PATHCONV=1
U=$(adb shell "su -c 'stat -c %u /data/data/com.termux'" | tr -d '\r')
P=/data/data/com.termux/files
adb shell "su -g $U -G 3003 $U -c 'export HOME=$P/home PREFIX=$P/usr; export PATH=$P/home/ai/usr/bin:$P/usr/bin; export LD_LIBRARY_PATH=$P/home/ai/usr/lib; export LD_PRELOAD=$P/usr/lib/libtermux-exec.so; cd $P/home; $1'" | tr -d '\r'
