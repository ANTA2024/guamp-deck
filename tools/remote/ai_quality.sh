#!/data/data/com.termux/files/usr/bin/sh
export LD_LIBRARY_PATH=$HOME/ai/usr/lib; BIN=$HOME/ai/usr/bin; M=$HOME/ai/models/qwen2.5-0.5b-q4km.gguf
$BIN/llama-completion -m $M -t 4 -C 0xF0 --cpu-strict 1 -n 70 --temp 0 -no-cnv -p "$1" 2>/dev/null | head -c 500
