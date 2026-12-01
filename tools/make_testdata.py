"""Genera datos de prueba SINTETICOS (claramente identificados). Uso: python -I make_testdata.py <outdir>
- guamp-test.cbz     : comic de 3 paginas PNG de colores
- corrupto.epub      : bytes aleatorios con extension .epub (prueba de archivo corrupto)
- tone.wav           : tono de 440 Hz, 3 s
- guamp-test.gb      : ROM homebrew minima de Game Boy escrita para estas pruebas (rayas con scroll horizontal); sin derechos de terceros
"""
import os, struct, sys, wave, zipfile, zlib, math, random

out = sys.argv[1]
os.makedirs(out, exist_ok=True)


def png(w, h, rgb):
    raw = b"".join(b"\x00" + bytes(rgb) * w for _ in range(h))
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b"")


with zipfile.ZipFile(os.path.join(out, "guamp-test.cbz"), "w") as z:
    for i, c in enumerate([(200, 60, 40), (40, 160, 80), (50, 90, 200)], 1):
        z.writestr("page%02d.png" % i, png(240, 340, c))

open(os.path.join(out, "corrupto.epub"), "wb").write(random.Random(1).randbytes(4096))

with wave.open(os.path.join(out, "tone.wav"), "wb") as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(22050)
    w.writeframes(b"".join(struct.pack("<h", int(12000 * math.sin(2 * math.pi * 440 * n / 22050))) for n in range(22050 * 3)))

# ---- ROM Game Boy minima ----
LOGO = bytes.fromhex("CEED6666CC0D000B03730083000C000D0008111F8889000EDCCC6EE6DDDDD999BBBB67636E0EECCCDDDC999FBBB9333E")
rom = bytearray(0x8000)
rom[0x100:0x104] = b"\x00\xC3\x50\x01"
rom[0x104:0x134] = LOGO
rom[0x134:0x13E] = b"GUAMPTEST\x00"
rom[0x147] = 0; rom[0x148] = 0; rom[0x149] = 0
chk = 0
for b in rom[0x134:0x14D]:
    chk = (chk - b - 1) & 0xFF
rom[0x14D] = chk
code = bytes([
    0xF3,                    # di
    0x31, 0xFE, 0xFF,        # ld sp,$FFFE
    0xF0, 0x44, 0xFE, 0x90, 0x38, 0xFA,   # w1: ldh a,[LY]; cp 144; jr c,w1
    0xAF, 0xE0, 0x40,        # xor a; ldh [LCDC],a  (LCD off)
    0x21, 0x00, 0x80,        # ld hl,$8000
    0x06, 0x10,              # ld b,16
    0x3E, 0xAA,              # ld a,$AA
    0x22, 0x05, 0x20, 0xFC,  # l: ld [hl+],a; dec b; jr nz,l
    0x3E, 0xE4, 0xE0, 0x47,  # ld a,$E4; ldh [BGP],a
    0x3E, 0x91, 0xE0, 0x40,  # ld a,$91; ldh [LCDC],a  (LCD on, BG on)
    0xF0, 0x44, 0xFE, 0x90, 0x20, 0xFA,   # m: ldh a,[LY]; cp 144; jr nz,m
    0xF0, 0x43, 0x3C, 0xE0, 0x43,         # ldh a,[SCX]; inc a; ldh [SCX],a
    0xF0, 0x44, 0xFE, 0x90, 0x28, 0xFA,   # w2: ldh a,[LY]; cp 144; jr z,w2
    0x18, 0xED,              # jr m  (-19)
])
rom[0x150:0x150 + len(code)] = code
# comprobar saltos relativos: m empieza en offset 0x150+len(w1..LCDC on)
open(os.path.join(out, "guamp-test.gb"), "wb").write(rom)
print("ok", sorted(os.listdir(out)))
