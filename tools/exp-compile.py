"""EXP-002 (A/B/A) con hipotesis tecnica: el filtro de compilacion ART explica la dispersion de arranque en frio de GUAMP (tandas 230-250 ms vs 315-375 ms de v0.3.0).
A = speed-profile (estado actual), B = verify (sin compilar: como justo tras instalar). Cambio por-app y REVERSIBLE; se deja SIEMPRE en speed-profile.
Regla fijada antes: B 'explica' la dispersion si su mediana difiere >=15 % y los IQR no se solapan. Uso: python -X utf8 -I exp-compile.py [n]"""
import os, re, statistics as st, subprocess, sys, time
n = int(sys.argv[1]) if len(sys.argv) > 1 else 10
T0 = time.time(); BUDGET = 270   # tope duro del lote: 4,5 min
def sh(c):
    if time.time() - T0 > BUDGET: sys.exit("TOPE DE TIEMPO: lote abortado (resultados parciales no guardados; reducir n)")
    return subprocess.run(["adb", "shell", c], capture_output=True, text=True, errors="replace", timeout=30).stdout.replace("\r", "")
def cold():
    sh("am force-stop app.guamp.deck"); time.sleep(1.2)
    m = re.search(r"TotalTime: (\d+)", sh("am start -W -n app.guamp.deck/.MainActivity")); sh("input keyevent 3"); time.sleep(0.8)
    return int(m.group(1))
def phase(name, mode):
    sh(f"cmd package compile -m {mode} -f app.guamp.deck"); st_ = re.search(r"status=(\S+)\]", sh("dumpsys package dexopt | grep -A2 '\[app.guamp.deck\]'")).group(1)
    cold(); v = [cold() for _ in range(n)]; return name, st_, v
def q(v): s = sorted(v); k = len(s); return s[k // 4], s[(3 * k) // 4]
sh("input keyevent 224; input keyevent 82; input keyevent 3")
P = [phase("A1", "speed-profile"), phase("B", "verify"), phase("A2", "speed-profile")]
sh("cmd package compile -m speed-profile -f app.guamp.deck")
final = re.search(r"status=(\S+)\]", sh("dumpsys package dexopt | grep -A2 '\[app.guamp.deck\]'")).group(1)
out = [f"# EXP-002 compile filter {time.strftime('%Y-%m-%dT%H:%M:%S')} n={n}", f"estado final={final}"]
for nm, s_, v in P: lo, hi = q(v); out.append(f"{nm} filtro={s_} mediana={st.median(v):.0f} IQR=[{lo},{hi}] min={min(v)} max={max(v)} datos={v}")
a = st.mean([st.median(P[0][2]), st.median(P[2][2])]); b = st.median(P[1][2]); d = (b - a) / a * 100
sep = q(P[1][2])[0] > max(q(P[0][2])[1], q(P[2][2])[1]) or q(P[1][2])[1] < min(q(P[0][2])[0], q(P[2][2])[0])
out.append(f"DECISION: B vs A = {d:+.1f} %, IQR separados={sep} -> " + ("EXPLICA la dispersion (efecto de compilacion)" if abs(d) >= 15 and sep else "NO explica la dispersion"))
open(os.path.join(os.path.dirname(__file__), "..", "docs", "experimentos", "EXP-002-compile-filter.txt"), "w", encoding="utf-8").write("\n".join(out) + "\n")
print("\n".join(out))
