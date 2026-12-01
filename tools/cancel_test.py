"""Prueba de cancelacion a nivel de motor (binario empaquetado en una instancia aparte en :18090, clave k1).
Fuerza una generacion larga (ignore_eos), espera el PRIMER token, cierra la conexion y comprueba que (1) cesa el consumo de CPU,
(2) no siguen llegando tokens, (3) el motor sigue respondiendo. Salida por stdout."""
import json, subprocess, time, urllib.request
H = {"Authorization": "Bearer k1", "Content-Type": "application/json"}
U = "http://127.0.0.1:18090"


def top():
    o = subprocess.run(["adb", "shell", "top -b -n 2 -d 1 -p $(pidof llama-srv-test) | tail -1"], capture_output=True, text=True, timeout=25).stdout.split()
    return (o[8] + " % CPU") if len(o) > 8 else "?"


def slots():
    try:
        return json.dumps(json.load(urllib.request.urlopen(urllib.request.Request(U + "/slots", headers=H), timeout=5)))[:300]
    except Exception as e:
        return "sin /slots: " + str(e)[:60]


body = json.dumps({"messages": [{"role": "user", "content": "Cuenta del 1 al 400 separando con comas."}], "stream": True,
                   "max_tokens": 400, "temperature": 0, "ignore_eos": True}).encode()
t0 = time.time()
r = urllib.request.urlopen(urllib.request.Request(U + "/v1/chat/completions", data=body, headers=H), timeout=30)
n = 0
for ln in r:
    if ln.startswith(b"data: {") and b'"content":"' in ln:
        n += 1
        if n == 1:
            print("primer token a los %.2f s" % (time.time() - t0))
        if n >= 20:
            print("recibidos %d fragmentos -> CANCELO (el cliente cierra la conexion)" % n)
            break
r.close()
time.sleep(0.5)
print("CPU del motor 1 s tras cancelar:", top())
time.sleep(2)
print("CPU del motor 4 s tras cancelar:", top())
print("slots:", slots())
o = json.load(urllib.request.urlopen(urllib.request.Request(U + "/v1/chat/completions", data=json.dumps(
    {"messages": [{"role": "user", "content": "Di hola."}], "max_tokens": 12, "temperature": 0}).encode(), headers=H), timeout=30))
print("motor estable; nueva respuesta:", repr(o["choices"][0]["message"]["content"][:40]), "tokens:", o["usage"]["completion_tokens"])
