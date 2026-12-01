"""Benchmark de emulacion por ADB (solo lectura). Mide con la app EN PRIMER PLANO:
  - FPS de presentacion real (timestamps de SurfaceFlinger), media y peor intervalo
  - temperaturas (zonas cpu/gpu y bateria), CPU y memoria (PSS) del proceso
Uso: python -I emubench.py <paquete> <segundos> <etiqueta>  -> docs/bench/emu-<etiqueta>.txt
"""
import re, statistics, subprocess, sys, time, os

pkg, secs, tag = sys.argv[1], int(sys.argv[2]), sys.argv[3]
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs", "bench")
os.makedirs(root, exist_ok=True)


def sh(cmd):
    return subprocess.run(["adb", "shell", cmd], capture_output=True, text=True, errors="replace").stdout


def layer():
    for l in sh("dumpsys SurfaceFlinger --list").splitlines():
        if l.startswith(pkg + "/") and l.endswith("#0") and "ActivityRecord" not in l:
            return l.strip()
    return None


def fps(lay):
    out = sh(f"dumpsys SurfaceFlinger --latency '{lay}'").splitlines()
    ts = []
    for l in out[1:]:
        p = l.split()
        if len(p) == 3 and p[1].isdigit() and int(p[1]) < 2**62 and int(p[1]) > 0:
            ts.append(int(p[1]))
    if len(ts) < 10:
        return None, None
    d = [(b - a) / 1e6 for a, b in zip(ts, ts[1:]) if b > a]
    span = (ts[-1] - ts[0]) / 1e9
    return (len(ts) - 1) / span, max(d)


def temps():
    r = {}
    for z in sh("for z in /sys/class/thermal/thermal_zone*; do echo $(cat $z/type) $(cat $z/temp); done").splitlines():
        p = z.split()
        if len(p) == 2 and p[0] in ("cpu-1-0-usr", "cpu-1-2-usr", "gpu-usr", "pm6125-tz"):
            try: r[p[0]] = int(p[1]) / 1000
            except ValueError: pass
    m = re.search(r"temperature: (\d+)", sh("dumpsys battery"))
    if m: r["bateria"] = int(m.group(1)) / 10
    return r


def cpu_pss():
    pid = sh(f"pidof {pkg}").strip().split()
    c = None
    if pid:
        t = sh(f"top -b -n 1 -p {pid[0]}").splitlines()
        for l in t:
            if l.strip().startswith(pid[0]):
                try: c = float(l.split()[8])
                except (ValueError, IndexError): pass
    m = re.search(r"TOTAL PSS:\s+(\d+)", sh(f"dumpsys meminfo {pkg}"))
    return c, int(m.group(1)) / 1024 if m else None


lay = layer()
lines = [f"# emubench {tag}  paquete={pkg}  capa={lay}  duracion={secs}s  {time.strftime('%Y-%m-%dT%H:%M:%S')}"]
if not lay:
    lines.append("ERROR: no se encontro la capa de la app en primer plano")
else:
    fl, worst, cp, ps, tt = [], [], [], [], []
    t0 = time.time()
    while time.time() - t0 < secs:
        f, w = fps(lay)
        c, p = cpu_pss()
        t = temps()
        if f: fl.append(f); worst.append(w)
        if c is not None: cp.append(c)
        if p: ps.append(p)
        tt.append(t)
        lines.append(f"t={time.time()-t0:5.1f}s fps={f and round(f,2)} peor_intervalo_ms={w and round(w,1)} cpu%={c} pss_mb={p and round(p,1)} temps={t}")
        time.sleep(3)
    def st(x): return f"mediana={statistics.median(x):.2f} min={min(x):.2f} max={max(x):.2f}" if x else "sin datos"
    lines.append("== RESUMEN")
    lines.append("FPS presentacion: " + st(fl))
    lines.append("Peor intervalo (ms): " + st(worst))
    lines.append("CPU% proceso: " + st(cp))
    lines.append("PSS MB: " + st(ps))
    if tt:
        for k in tt[0]:
            v = [x[k] for x in tt if k in x]
            lines.append(f"Temp {k}: inicio={v[0]:.1f} fin={v[-1]:.1f} max={max(v):.1f}")
open(os.path.join(root, f"emu-{tag}.txt"), "w", encoding="utf-8").write("\n".join(lines) + "\n")
print("\n".join(lines[-8:]))
