"""Suite de rendimiento reproducible (solo lectura salvo abrir/cerrar apps). Uso: python -X utf8 -I perf.py <etiqueta> [n]
Mide, INTERCALANDO las apps (A,B,C,A,B,C...) para que la deriva termica/de fondo afecte por igual:
 - arranque en frio (force-stop + am start -W TotalTime) y en caliente (HOME + am start -W) de GUAMP, launcher Motorola y Ajustes
 - mediana, IQR, minimo, maximo; temperatura de bateria y de zonas CPU antes/despues; estado de carga; frecuencia actual
Registro crudo en docs/bench/perf-<etiqueta>.txt"""
import os, re, statistics as st, subprocess, sys, time
tag = sys.argv[1]; n = int(sys.argv[2]) if len(sys.argv) > 2 else 10
# Ajustes se retiro del lote por defecto: abrirlo repetidamente es lo que se observo en pantalla y no aporta a GUAMP.
# Motorola en caliente: HOME ya esta en el launcher, am start no lanza nada y NO imprime TotalTime -> SIN DATOS (no comparable).
APPS = {"GUAMP": ("app.guamp.deck", "app.guamp.deck/.MainActivity"),
        "Motorola": ("com.motorola.launcher3", "com.motorola.launcher3/com.android.launcher3.CustomizationPanelLauncher"),
        }
if os.environ.get("PERF_SETTINGS") == "1": APPS["Ajustes"] = ("com.android.settings", "com.android.settings/.Settings")
T0 = time.time(); BUDGET = 270   # tope duro del lote: 4,5 min
def sh(c):
    if time.time() - T0 > BUDGET: sys.exit("TOPE DE TIEMPO: lote abortado (resultados parciales no guardados; reducir n)")
    return subprocess.run(["adb", "shell", c], capture_output=True, text=True, errors="replace", timeout=30).stdout.replace("\r", "")
def env():
    b = sh("dumpsys battery"); t = {m[0]: int(m[1]) / 1000 for m in re.findall(r"^(\S+) (\d+)$", sh("for z in /sys/class/thermal/thermal_zone*; do echo $(cat $z/type) $(cat $z/temp); done"), re.M) if m[0] in ("cpu-1-0-usr", "cpu-1-2-usr", "gpu-usr")}
    f = sh("cat /sys/devices/system/cpu/cpu4/cpufreq/scaling_cur_freq").strip()
    return f"bat={re.search(r'temperature: (\d+)', b).group(1)}/10C nivel={re.search(r'level: (\d+)', b).group(1)} AC/USB={re.search(r'(AC|USB) powered: (true|false)', b) and 'cargando' if 'powered: true' in b else 'bateria'} cpu={t} cpu4_freq={f}kHz"
def start(app, cold):
    pkg, act = APPS[app]
    if cold: sh(f"am force-stop {pkg}"); time.sleep(1.2)
    else: sh("input keyevent 3"); time.sleep(1.2)
    m = re.search(r"TotalTime: (\d+)", sh(f"am start -W -n {act}")); sh("input keyevent 3"); time.sleep(0.8)
    return int(m.group(1)) if m else None
def q(v): s = sorted(v); k = len(s); return s[k // 4], s[(3 * k) // 4]
sh("input keyevent 224; input keyevent 82; input keyevent 3"); out = [f"# perf {tag} {time.strftime('%Y-%m-%dT%H:%M:%S')} n={n}", "version GUAMP: " + sh("dumpsys package app.guamp.deck | grep versionName").strip(), "antes: " + env()]
for cold in (True, False):
    for a in APPS: start(a, cold)            # calentamiento (descartado)
    res = {a: [] for a in APPS}
    for _ in range(n):
        for a in APPS: res[a].append(start(a, cold))
    out.append(f"\n## {'FRIO' if cold else 'CALIENTE'}  (intercalado, tras 1 ronda descartada)")
    for a, v in res.items():
        v = [x for x in v if x]
        if not v: out.append(f"{a:9s} SIN DATOS (am start -W no devolvio TotalTime)"); continue
        lo, hi = q(v)
        out.append(f"{a:9s} n={len(v)} mediana={st.median(v):.0f} ms IQR=[{lo},{hi}] min={min(v)} max={max(v)} datos={v}")
    out.append("despues: " + env())
os.makedirs(os.path.join(os.path.dirname(__file__), "..", "docs", "bench"), exist_ok=True)
open(os.path.join(os.path.dirname(__file__), "..", "docs", "bench", f"perf-{tag}.txt"), "w", encoding="utf-8").write("\n".join(out) + "\n")
print("\n".join(out))
