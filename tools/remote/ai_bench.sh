#!/data/data/com.termux/files/usr/bin/sh
# uso: ai_bench.sh <mascara hex o "-"> <hilos>   (mascara CPU nativa de llama.cpp; taskset rompe LD_LIBRARY_PATH bajo termux-exec)
export LD_LIBRARY_PATH=$HOME/ai/usr/lib; BIN=$HOME/ai/usr/bin; M=$HOME/ai/models/qwen2.5-0.5b-q4km.gguf
if [ "$1" != "-" ]; then $BIN/llama-bench -m $M -p 128 -n 64 -r 3 -t "$2" -C "$1" --cpu-strict 1 -o md 2>&1 | grep -v load_backend
else $BIN/llama-bench -m $M -p 128 -n 64 -r 3 -t "$2" -o md 2>&1 | grep -v load_backend; fi
