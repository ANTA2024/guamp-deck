"""Experimento controlado A/B/A por ADB. BASELINE(A1) -> CAMBIO(B) -> RESTAURACION(A2) -> CONFIRMACION.
Cambio reversible y NO persistente (se pierde al reiniciar). Uso: python -I abtest.py <id> <ruta_proc> <valorA> <valorB> [n]
Metrica: tiempo de arranque en frio (am start -W TotalTime, ms) de Ajustes y Termux, n repeticiones por fase, mediana e IQR.
Regla de decision (fijada antes de medir): se acepta B solo si la mediana mejora >=10 % en AMBAS apps y los
intervalos intercuartiles de A1 y A2 no se solapan con el de B. En cualquier otro caso: NO se aplica cambio persistente.
"""
import os, re, statistics, subprocess, sys, time

exp, path, A, B = sys.argv[1:5]
n = int(sys.argv[5]) if len(sys.argv) > 5 else 10
APPS = {"Ajustes": "com.android.settings/.Settings", "Termux": "com.termux/.app.TermuxActivity"}


def sh(c): return subprocess.run(["adb", "shell", c], capture_output=True, text=True, errors="replace").stdout
def su(c): return sh(f"su -c '{c}'")


def cold(act):
    pkg = act.split("/")[0]
    sh(f"am force-stop {pkg}"); time.sleep(1.5)
    m = re.search(r"TotalTime: (\d+)", sh(f"am start -W -n {act}"))
    sh("input keyevent 3"); time.sleep(1.5)
    return int(m.group(1)) if m else None


def phase(name, val):
    su(f"echo {val} > {path}")
    got = su(f"cat {path}").strip()
    # estabilizar: descartar la primera muestra de cada app (caches frias del cambio)
    for act in APPS.values(): cold(act)
    res = {k: [x for x in (cold(a) for _ in range(n)) if x] for k, a in APPS.items()}
    bat = re.search(r"level: (\d+)", sh("dumpsys battery")); tmp = re.search(r"temperature: (\d+)", sh("dumpsys battery"))
    mem = re.search(r"MemAvailable:\s+(\d+)", sh("cat /proc/meminfo"))
    return {"name": name, "valor": got, "res": res, "bat": bat and bat.group(1), "temp": tmp and int(tmp.group(1)) / 10, "memavail_mb": mem and int(mem.group(1)) // 1024}


def q(x):
    s = sorted(x); k = len(s)
    return s[k // 4], s[(3 * k) // 4]


orig = su(f"cat {path}").strip()
sh("input keyevent 224")
out = [f"# {exp}  {time.strftime('%Y-%m-%dT%H:%M:%S')}  ruta={path}  A={A}  B={B}  n={n}  valor original={orig}"]
phases = [phase("A1 baseline", A), phase("B cambio", B), phase("A2 restauracion", A)]
su(f"echo {orig} > {path}")  # dejar SIEMPRE el valor original
out.append(f"confirmacion: valor final={su(f'cat {path}').strip()} (original {orig})")
for p in phases:
    out.append(f"\n## {p['name']}  valor={p['valor']}  bateria={p['bat']}%  temp={p['temp']}C  MemAvailable={p['memavail_mb']}MB")
    for k, v in p["res"].items():
        lo, hi = q(v)
        out.append(f"{k}: n={len(v)} mediana={statistics.median(v):.0f} ms  IQR=[{lo},{hi}]  min={min(v)} max={max(v)}  datos={v}")
ok = True
for k in APPS:
    a = [statistics.median(phases[0]["res"][k]), statistics.median(phases[2]["res"][k])]
    b = statistics.median(phases[1]["res"][k])
    base = statistics.mean(a)
    gain = (base - b) / base * 100
    lo_b, hi_b = q(phases[1]["res"][k])
    sep = hi_b < min(q(phases[0]["res"][k])[0], q(phases[2]["res"][k])[0])
    out.append(f"\nDECISION {k}: mediana A1/A2={a[0]:.0f}/{a[1]:.0f}, B={b:.0f}  mejora={gain:+.1f}%  IQR separados={sep}")
    ok = ok and gain >= 10 and sep
out.append("\nVEREDICTO: " + ("B cumple la regla -> candidato a perfil (aun sin aplicar de forma persistente)" if ok else "B NO cumple la regla -> sin cambio persistente; se restauro el valor original"))
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs", "experimentos")
os.makedirs(root, exist_ok=True)
open(os.path.join(root, f"{exp}.txt"), "w", encoding="utf-8").write("\n".join(out) + "\n")
print("\n".join(out))
