"""Toca el nodo cuyo TEXTO es exactamente el dado (no content-desc). Uso: pick.py "texto exacto" """
import re, subprocess, sys, xml.etree.ElementTree as ET
subprocess.run(["adb","shell","uiautomator","dump","/sdcard/ui.xml"],capture_output=True)
x=subprocess.run(["adb","exec-out","cat","/sdcard/ui.xml"],capture_output=True).stdout.decode("utf-8","replace")
for n in ET.fromstring(x[x.index("<hierarchy"):]).iter("node"):
    if n.get("text")==sys.argv[1]:
        l,t,r,b=map(int,re.findall(r"\d+",n.get("bounds"))); subprocess.run(["adb","shell","input","tap",str((l+r)//2),str((t+b)//2)]); print("pick",l,t); sys.exit(0)
print("NO"); sys.exit(1)
