"""Comparacion de modelos con el MISMO motor empaquetado y el MISMO conjunto de 8 tareas en español (temperatura 0, ctx 2048).
Uso: python -X utf8 -I model-compare.py <nombre.gguf> <etiqueta>   (el .gguf ya esta en Android/data/app.guamp.deck/files/models/)
Reanudable: guarda parciales en docs/bench/modelos-<etiqueta>.json; topes: 30 s por comando adb, 300 s por lote; aborta si bateria >= 42 C
o MemAvailable < 1,2 GB. Puerto efimero 18091 con clave de prueba, solo loopback; el servidor de prueba se mata al terminar (pid exacto)."""
import json, os, re, subprocess, sys, time, urllib.request

name, tag = sys.argv[1], sys.argv[2]
T0 = time.time()
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs", "bench", f"modelos-{tag}.json")
R = json.load(open(OUT, encoding="utf-8")) if os.path.exists(OUT) else {"tareas": {}}
H = {"Authorization": "Bearer cmp", "Content-Type": "application/json"}
U = "http://127.0.0.1:18091"
MODEL = f"/sdcard/Android/data/app.guamp.deck/files/models/{name}"


def sh(c, t=30):
    if time.time() - T0 > 300:
        sys.exit("TOPE 300 s: parciales guardados; relanzar para reanudar")
    return subprocess.run(["adb", "shell", c], capture_output=True, text=True, errors="replace", timeout=t).stdout.replace("\r", "")


def bat():
    return int(re.search(r"temperature: (\d+)", sh("dumpsys battery")).group(1)) / 10


def save():
    json.dump(R, open(OUT, "w", encoding="utf-8"), ensure_ascii=False, indent=1)


TASKS = [
    ("comprension", "Lee: «María dejó las llaves en la mesa de la cocina antes de salir al trabajo.» ¿Dónde dejó María las llaves?", lambda a: "mesa" in a.lower() and "cocina" in a.lower()),
    ("resumen", "Resume en UNA frase: «La fotosíntesis es el proceso por el cual las plantas, algas y algunas bacterias convierten la luz solar, el agua y el dióxido de carbono en glucosa y oxígeno. Ocurre en los cloroplastos y es la base de casi todas las cadenas alimentarias.»", lambda a: ("luz" in a.lower() or "solar" in a.lower()) and ("glucosa" in a.lower() or "oxígeno" in a.lower()) and len(a) < 330),
    ("instrucciones", "Escribe exactamente tres nombres de frutas en MAYÚSCULAS, separados por comas, y nada más.", lambda a: re.fullmatch(r"\s*[A-ZÁÉÍÓÚÑ]+\s*,\s*[A-ZÁÉÍÓÚÑ]+\s*,\s*[A-ZÁÉÍÓÚÑ]+\.?\s*", a.strip()) is not None),
    ("extraccion", "Del texto «Pedro Gómez, nacido el 12/03/1985, vive en Valencia y trabaja como ingeniero.» devuelve solo un JSON con las claves nombre, ciudad y profesion.", lambda a: all(k in a for k in ("Pedro", "Valencia", "ingeniero"))),
    ("correccion", "Corrige la ortografía de esta frase y devuélvela sola: «ayer fuimos a la playa y nos izo muy buen dia, aver si bamos otra ves.»", lambda a: "vamos" in a.lower() and "vez" in a.lower() and "bamos" not in a.lower()),
    ("traduccion", "Traduce al inglés: «Mañana iremos al mercado a comprar pan y fruta.»", lambda a: "tomorrow" in a.lower() and "bread" in a.lower()),
    ("factual", "¿Cuál es la capital de Francia y cuántos días tiene un año bisiesto? Responde brevemente.", lambda a: "parís" in a.lower() and "366" in a),
    ("razonamiento", "Tengo 3 manzanas, regalo 1 y luego compro 4. ¿Cuántas manzanas tengo? Responde solo con el número.", lambda a: re.search(r"\b6\b", a) is not None),
]

mem0 = int(re.search(r"MemAvailable:\s+(\d+)", sh("cat /proc/meminfo")).group(1)) // 1024
if mem0 < 1200 or bat() >= 42:
    sys.exit(f"ABORTO de seguridad: MemAvailable={mem0} MB, bateria={bat()} C")
R["modelo"] = name; R["memavail_inicio_MB"] = mem0; R["bat_inicio_C"] = bat(); R["ctx"] = 2048
sh("pkill -x llama-srv-cmp 2>/dev/null; true")
sh("cp /data/local/tmp/llama-srv-test /data/local/tmp/llama-srv-cmp 2>/dev/null; true")
t_load = time.time()
sh(f"nohup /data/local/tmp/llama-srv-cmp -m {MODEL} --host 127.0.0.1 --port 18091 -c 2048 -t 4 -C 0xF0 --cpu-strict 1 --api-key cmp --no-webui -np 1 --no-warmup >/dev/null 2>&1 &")
subprocess.run(["adb", "forward", "tcp:18091", "tcp:18091"], capture_output=True)
ok = False
for _ in range(60):
    try:
        if urllib.request.urlopen(urllib.request.Request(U + "/health", headers=H), timeout=3).status == 200:
            ok = True; break
    except Exception:
        time.sleep(1.5)
if not ok:
    sh("kill $(pidof llama-srv-cmp) 2>/dev/null; true"); sys.exit("el motor no arranco (memoria/compatibilidad): experimento cancelado")
PID = sh("pidof llama-srv-cmp").strip()
R["carga_s"] = round(time.time() - t_load, 1)
peak = 0
for tid, prompt, check in TASKS:
    if tid in R["tareas"]:
        continue
    if bat() >= 42:
        R["abortado"] = "limite termico"; break
    body = json.dumps({"messages": [{"role": "user", "content": prompt}], "stream": True, "max_tokens": 160, "temperature": 0}).encode()
    t0 = time.time(); first = None; out = []; tim = {}
    resp = urllib.request.urlopen(urllib.request.Request(U + "/v1/chat/completions", data=body, headers=H), timeout=120)
    for ln in resp:
        if not ln.startswith(b"data: {"):
            continue
        j = json.loads(ln[6:])
        ch = j.get("choices") or []
        if ch:
            c = (ch[0].get("delta") or {}).get("content")
            if c:
                if first is None: first = time.time() - t0
                out.append(c)
        if j.get("timings"): tim = j["timings"]
    ans = "".join(out)
    rss = re.search(r"VmRSS:\s+(\d+)", sh(f"cat /proc/{PID}/status")); peak = max(peak, int(rss.group(1)) // 1024 if rss else 0)
    R["tareas"][tid] = {"ok": bool(check(ans)), "ttft_s": round(first or -1, 2), "gen_tps": round(tim.get("predicted_per_second", 0), 1),
                        "prompt_tps": round(tim.get("prompt_per_second", 0), 1), "tokens": tim.get("predicted_n"), "respuesta": ans.strip()[:400]}
    save()
R["rss_pico_MB"] = peak; R["bat_fin_C"] = bat(); R["memavail_fin_MB"] = int(re.search(r"MemAvailable:\s+(\d+)", sh("cat /proc/meminfo")).group(1)) // 1024
try:
    R["estable_tras_pruebas"] = urllib.request.urlopen(urllib.request.Request(U + "/health", headers=H), timeout=3).status == 200
except Exception:
    R["estable_tras_pruebas"] = False
sh(f"kill {PID} 2>/dev/null; true"); subprocess.run(["adb", "forward", "--remove", "tcp:18091"], capture_output=True)
R["aciertos"] = f'{sum(1 for v in R["tareas"].values() if v["ok"])}/{len(R["tareas"])}'
R["segundos_lote"] = int(time.time() - T0)
save(); print(json.dumps({k: v for k, v in R.items() if k != "tareas"}, ensure_ascii=False, indent=1))
for k, v in R["tareas"].items(): print(k, "OK" if v["ok"] else "FALLA", f'ttft={v["ttft_s"]}s gen={v["gen_tps"]}t/s ::', v["respuesta"][:110].replace("\n", " "))
