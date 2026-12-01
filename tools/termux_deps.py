"""Calcula (SOLO LECTURA) que .deb faltarian para un paquete de Termux dado lo ya instalado en el telefono.
Uso: python -I termux_deps.py <paquete> <instalados.txt>   (instalados.txt = 'pkg version' por linea)
Descarga el indice oficial de packages.termux.dev (aarch64) y lo analiza; no instala nada."""
import gzip, re, sys, urllib.request

pkg, inst_file = sys.argv[1], sys.argv[2]
URL = "https://packages.termux.dev/apt/termux-main/dists/stable/main/binary-aarch64/Packages"
raw = urllib.request.urlopen(URL, timeout=120).read().decode("utf-8", "replace")
db = {}
for block in raw.split("\n\n"):
    d = dict(re.findall(r"^([A-Za-z0-9-]+): (.*)$", block, re.M))
    if "Package" in d: db[d["Package"]] = d
inst = {l.split()[0]: l.split()[1] for l in open(inst_file, encoding="utf-8") if l.strip()}
need, seen = [], set()

def visit(p):
    if p in seen: return
    seen.add(p)
    d = db.get(p)
    if not d: print("  (no esta en el indice:", p, ")"); return
    for dep in re.split(r",\s*", d.get("Depends", "")):
        name = re.split(r"[ |(]", dep.strip())[0]
        if name: visit(name)
    if p not in inst: need.append(p)

visit(pkg)
print("faltan", len(need), "paquetes:")
for p in need:
    d = db[p]
    print(f"{p} {d['Version']} {d['Filename']} sha256={d['SHA256']} size={d['Size']}")
