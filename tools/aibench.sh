#!/usr/bin/env bash
# Benchmark de IA local (llama.cpp, CPU) por ADB. Modelo: Qwen2.5-0.5B-Instruct Q4_K_M (Apache-2.0).
# Mide: tokens/s de prompt (pp128) y generacion (tg64), memoria maxima (VmHWM), temperatura antes/despues.
# Configuraciones: A=4 hilos fijados a los 4 nucleos rapidos (cpu4-7), B=8 hilos sin fijar, C=4 hilos en nucleos pequenos (cpu0-3).
# NO mide consumo energetico: con el cable USB conectado la corriente de bateria incluye la carga.
OUT="$(dirname "$0")/../docs/bench/ai-qwen2.5-0.5b-q4km.txt"; mkdir -p "$(dirname "$OUT")"
M=/data/data/com.termux/files/home/ai/models/qwen2.5-0.5b-q4km.gguf
T() { for z in /sys/class/thermal/thermal_zone*; do :; done; adb shell "for z in /sys/class/thermal/thermal_zone*; do echo \$(cat \$z/type) \$(cat \$z/temp); done" | tr -d '\r' | grep -E "^(cpu-1-0-usr|cpu-1-2-usr|gpu-usr) " | awk '{printf "%s=%.1fC ",$1,$2/1000}'; adb shell dumpsys battery | grep -m1 temperature | awk '{printf "bateria=%.1fC",$2/10}'; echo; }
{
echo "# aibench $(date -Iseconds)  modelo=qwen2.5-0.5b-instruct-q4_k_m (491 MB)  llama.cpp 1.1.0 (paquete Termux) backend=CPU"
adb shell "cat /proc/meminfo | grep -E 'MemAvailable|SwapFree'" | tr -d '\r'
for cfg in "A|4|0xF0" "B|8|-" "C|4|0x0F"; do
  IFS='|' read -r name th pin <<< "$cfg"
  echo; echo "## config $name: hilos=$th afinidad=mascara $pin"; echo "antes:   $(T)"
  if [ "$pin" = "-" ]; then MASK=""; else MASK="-C $pin --cpu-strict 1"; fi
  bash "$(dirname "$0")/tx.sh" "llama-bench -m $M -p 128 -n 64 -r 3 -t $th $MASK -o md 2>&1 | grep -v load_backend" &
  PIDW=$!; sleep 8; PEAK=$(bash "$(dirname "$0")/tx.sh" "for p in \$(pidof llama-bench); do grep VmHWM /proc/\$p/status; done" | head -1); wait $PIDW
  echo "pico durante la prueba: $PEAK"; echo "despues: $(T)"; sleep 25
done
echo; echo "## calidad de respuesta (temperatura 0, 3 prompts fijos, 4 hilos fijados a cpu4-7)"
for q in "Explain in two sentences what a Game Boy is." "Write a Python function that returns the n-th Fibonacci number." "Resume en una frase por que el cielo es azul."; do
  echo "--- prompt: $q"; bash "$(dirname "$0")/tx.sh" "llama-completion -m $M -t 4 -C 0xF0 --cpu-strict 1 -n 70 --temp 0 -no-cnv -p \"$q\" 2>/dev/null | head -c 500"; echo
done
} 2>&1 | tee "$OUT"
