"""Toca el N-esimo (desde el final, 1=ultimo) nodo con texto exacto. Uso: pick-nth.py "PROBAR" 1"""
import re, subprocess, sys, xml.etree.ElementTree as ET
subprocess.run(["adb","shell","uiautomator","dump","/sdcard/ui.xml"],capture_output=True,timeout=30)
x=subprocess.run(["adb","exec-out","cat","/sdcard/ui.xml"],capture_output=True,timeout=30).stdout.decode("utf-8","replace")
ns=[n for n in ET.fromstring(x[x.index("<hierarchy"):]).iter("node") if n.get("text")==sys.argv[1]]
if len(ns)<int(sys.argv[2]): print("NO"); sys.exit(1)
l,t,r,b=map(int,re.findall(r"\d+",ns[-int(sys.argv[2])].get("bounds"))); subprocess.run(["adb","shell","input","tap",str((l+r)//2),str((t+b)//2)],timeout=30); print("tap",l,t)
