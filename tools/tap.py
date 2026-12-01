"""Toca un elemento de la UI del telefono por texto o content-desc (uiautomator). Uso: tap.py "texto" [--dump]"""
import re, subprocess, sys, xml.etree.ElementTree as ET
def dump():
    subprocess.run(["adb","shell","uiautomator","dump","/sdcard/ui.xml"],capture_output=True)
    x=subprocess.run(["adb","exec-out","cat","/sdcard/ui.xml"],capture_output=True).stdout.decode("utf-8","replace")
    return ET.fromstring(x[x.index("<hierarchy"):])
def main():
    want=sys.argv[1].lower()
    for attempt in range(5):
        if try_tap(want): return
        subprocess.run(["adb","shell","input","swipe","360","1200","360","500","300"]) # desplazar y reintentar
    print("NO ENCONTRADO:",want); sys.exit(1)
def try_tap(want):
    root=dump()
    for n in root.iter("node"):
        if want in (n.get("text","")+" "+n.get("content-desc","")).lower():
            l,t,r,b=map(int,re.findall(r"\d+",n.get("bounds")))
            subprocess.run(["adb","shell","input","tap",str((l+r)//2),str((t+b)//2)]); print("tap",(n.get("text") or n.get("content-desc"))[:40],(l+r)//2,(t+b)//2); return True
    return False
main()
