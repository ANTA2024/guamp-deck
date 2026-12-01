"""Bloque 1: PSS por modulo + fluidez (>=300 frames) + temperatura + CPU/wakelocks de GUAMP. Reanudable: guarda parciales en docs/bench/perf2-parcial.json.
Topes: 30 s por comando ADB, 270 s por lote. Uso: python -X utf8 -I perf2.py"""
import json, os, re, subprocess, sys, time
T0 = time.time(); D = os.path.dirname(os.path.abspath(__file__)); PART = os.path.join(D, "..", "docs", "bench", "perf2-parcial.json")
def sh(c):
    if time.time() - T0 > 270: sys.exit("TOPE 270 s: parciales guardados; relanzar para reanudar")
    return subprocess.run(["adb", "shell", c], capture_output=True, text=True, errors="replace", timeout=30).stdout.replace("\r", "")
def tap(t): subprocess.run([sys.executable, "-X", "utf8", "-I", os.path.join(D, "tap.py"), t], capture_output=True, timeout=30)
def pss(): m = re.search(r"TOTAL PSS:\s+(\d+)", sh("dumpsys meminfo app.guamp.deck")); return int(m.group(1)) // 1 if m else None
def temp(): return re.search(r"temperature: (\d+)", sh("dumpsys battery")).group(1)
R = json.load(open(PART)) if os.path.exists(PART) else {}
def save(): json.dump(R, open(PART, "w"), indent=1)
MODS = [("LEER", "EPUB · PDF"), ("JUGAR", "Retro · PSP"), ("EXPLORAR", "Web · Wikipedia"), ("MEDIA", "Música · vídeo"), ("LAB", "Termux · SSH"), ("TOOLS", "Diagnóstico · sensores")]
sh("input keyevent 224; input keyevent 82; input keyevent 3"); sh("am force-stop app.guamp.deck"); time.sleep(1); sh("am start -n app.guamp.deck/.MainActivity"); time.sleep(3)
if "inicio" not in R: R["inicio"] = {"temp_bat_dC": temp(), "pss_portada_KB": pss()}; save()
sh("dumpsys gfxinfo app.guamp.deck reset")
for name, sub in MODS:
    if name in R: continue
    try:
        tap(sub); time.sleep(2)
        for _ in range(3): sh("input swipe 360 1200 360 500 350"); sh("input swipe 360 500 360 1200 350")
        R[name] = {"pss_KB": pss()}
    except Exception as e: R[name] = {"SIN DATOS": repr(e)[:80]}
    save(); sh("input keyevent 4"); time.sleep(1)
for _ in range(25): sh("input swipe 360 1100 360 500 300")   # portada: relleno de frames
g = sh("dumpsys gfxinfo app.guamp.deck")
fr = re.search(r"Total frames rendered: (\d+)", g); jk = re.search(r"Janky frames: (\d+) \(([\d.]+)%\)", g)
pc = {k: re.search(k + r" percentile: (\d+)ms", g) for k in ("50th", "90th", "95th", "99th")}
R["fluidez"] = {"frames": fr and int(fr.group(1)), "janky": jk and (int(jk.group(1)), jk.group(2) + "%"), **{k: v and v.group(1) + "ms" for k, v in pc.items()}}
R["cpu_idle"] = sh("dumpsys cpuinfo | grep -m2 guamp.deck").strip() or "SIN DATOS"
R["wakelocks_guamp"] = sh("dumpsys power | grep -c -i 'guamp'").strip()
R["fin"] = {"temp_bat_dC": temp(), "pss_KB": pss(), "segundos": int(time.time() - T0)}; save()
print(json.dumps(R, indent=1, ensure_ascii=False))
