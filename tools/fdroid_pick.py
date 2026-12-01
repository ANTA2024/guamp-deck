"""Elige y descarga APKs arm64 de F-Droid verificando SHA-256 del indice oficial. Uso: fdroid_pick.py <indice.json> <outdir> pkg [pkg...]"""
import hashlib, json, sys, urllib.request, os
idx=json.load(open(sys.argv[1],encoding="utf-8")); out=sys.argv[2]; os.makedirs(out,exist_ok=True)
for pkg in sys.argv[3:]:
    p=idx["packages"].get(pkg)
    if not p: print(f"{pkg}: NO esta en F-Droid"); continue
    best=None
    for v in p["versions"].values():
        m=v["manifest"]; abis=m.get("nativecode")
        if abis and "arm64-v8a" not in abis: continue
        if m["usesSdk"]["minSdkVersion"]>30: continue
        if best is None or m["versionCode"]>best["manifest"]["versionCode"]: best=v
    if not best: print(f"{pkg}: sin version compatible arm64/API30"); continue
    f=best["file"]; url="https://f-droid.org/repo"+f["name"]; dst=os.path.join(out,os.path.basename(f["name"]))
    data=urllib.request.urlopen(url,timeout=600).read()
    ok=hashlib.sha256(data).hexdigest()==f["sha256"]
    print(f"{pkg}: v{best['manifest']['versionName']} ({best['manifest']['versionCode']}) {len(data)//1024} KB sha256={'OK' if ok else 'FALLA'}")
    if ok: open(dst,"wb").write(data)
