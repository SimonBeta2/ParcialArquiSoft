"""Verifica que el diagrama C4 (frontend/public/arquitectura.html) esté ordenado:
- ninguna caja se solapa con otra;
- ninguna línea atraviesa una caja ni se cruza con otra línea;
- cada línea empieza y termina en el borde de sus cajas;
- ninguna etiqueta tapa una caja, una línea ajena, otra etiqueta o el borde del límite;
- el texto cabe dentro de cada caja.
Uso:  python pruebas/verificar-diagrama.py
"""
import io
import json
import pathlib
import re
import sys

RAIZ = pathlib.Path(__file__).resolve().parent.parent
html = (RAIZ / "frontend" / "public" / "arquitectura.html").read_text(encoding="utf-8")
modelo = json.loads(re.search(r'<script type="application/json" id="modelo">(.*?)</script>', html, re.S).group(1))

# Ancho aproximado por carácter según la clase de texto (px)
ANCHO = {"nombre": 8.6, "tecno": 6.3, "desc": 6.6, "c-nombre": 8.0, "c-este": 6.1, "c-linea": 6.5, "etiqueta": 6.6}
errores = []
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")


def caja(n):
    """Rectángulo ocupado por el nodo (incluye la cabeza de las personas)."""
    arriba = 26 if n["tipo"] == "persona" else 0
    return (n["x"], n["y"] - arriba, n["x"] + n["w"], n["y"] + n["h"])


def solapan(a, b, margen=0):
    return a[0] < b[2] + margen and b[0] < a[2] + margen and a[1] < b[3] + margen and b[1] < a[3] + margen


def segmento_toca_rect(p, q, r, encoger=1):
    """Segmento ortogonal que entra al interior del rectángulo r."""
    x1, y1, x2, y2 = r[0] + encoger, r[1] + encoger, r[2] - encoger, r[3] - encoger
    if p[0] == q[0]:
        lo, hi = sorted((p[1], q[1]))
        return x1 < p[0] < x2 and lo < y2 and hi > y1
    lo, hi = sorted((p[0], q[0]))
    return y1 < p[1] < y2 and lo < x2 and hi > x1


def se_cruzan(s, t):
    (a, b), (c, d) = s, t
    hs, ht = a[1] == b[1], c[1] == d[1]
    if hs == ht:  # paralelos: solo es problema si se superponen sobre la misma recta
        if hs and a[1] == c[1]:
            return max(min(a[0], b[0]), min(c[0], d[0])) < min(max(a[0], b[0]), max(c[0], d[0]))
        if not hs and a[0] == c[0]:
            return max(min(a[1], b[1]), min(c[1], d[1])) < min(max(a[1], b[1]), max(c[1], d[1]))
        return False
    h, v = (s, t) if hs else (t, s)
    y, x = h[0][1], v[0][0]
    return (min(h[0][0], h[1][0]) <= x <= max(h[0][0], h[1][0])
            and min(v[0][1], v[1][1]) <= y <= max(v[0][1], v[1][1])
            and (x, y) not in (h[0], h[1], v[0], v[1]))


def en_borde(p, n):
    x0, y0, x1, y1 = n["x"], n["y"], n["x"] + n["w"], n["y"] + n["h"]
    dentro_x, dentro_y = x0 - 1 <= p[0] <= x1 + 1, y0 - 1 <= p[1] <= y1 + 1
    return (dentro_x and (abs(p[1] - y0) <= 1 or abs(p[1] - y1) <= 1)) or (dentro_y and (abs(p[0] - x0) <= 1 or abs(p[0] - x1) <= 1))


def rect_etiqueta(texto, x, y, anclaje):
    w = len(texto) * ANCHO["etiqueta"] + 6
    x0 = x - w / 2 if anclaje == "middle" else (x - 3 if anclaje == "start" else x - w + 3)
    return (x0, y - 12, x0 + w, y + 4)


for nv in modelo["niveles"]:
    nombre = nv["titulo"]
    nodos = {n["id"]: n for n in nv["nodos"]}
    cajas = {i: caja(n) for i, n in nodos.items()}

    # 1. Cajas que se solapan (con 10 px de aire) o que se salen del marco
    ids = list(nodos)
    for i, a in enumerate(ids):
        r = cajas[a]
        if r[0] < 0 or r[1] < 0 or r[2] > nv["w"] or r[3] > nv["h"]:
            errores.append(f"{nombre}: '{a}' se sale del marco")
        for b in ids[i + 1:]:
            if solapan(r, cajas[b], 10):
                errores.append(f"{nombre}: '{a}' y '{b}' están a menos de 10 px o se solapan")

    # 2. El texto cabe en cada caja
    for n in nv["nodos"]:
        if n["tipo"] == "clase":
            ancho = max([len(n["nombre"]) * ANCHO["c-nombre"], len(n["este"]) * ANCHO["c-este"]]
                        + [len(l) * ANCHO["c-linea"] + 16 for l in n.get("campos", []) + n.get("metodos", [])])
            alto = 42 + sum(8 + 15 * len(s) for s in (n.get("campos"), n.get("metodos")) if s)
        else:
            lineas = [(n["nombre"], "nombre"), ("[" + n["tecno"] + "]", "tecno")] + [(d, "desc") for d in n["desc"]]
            ancho = max(len(t) * ANCHO[c] for t, c in lineas) + 12
            alto = 16 * len(lineas) + 12
        if ancho > n["w"]:
            errores.append(f"{nombre}: el texto de '{n['id']}' no cabe a lo ancho ({ancho:.0f} > {n['w']})")
        if alto > n["h"]:
            errores.append(f"{nombre}: el texto de '{n['id']}' no cabe a lo alto ({alto:.0f} > {n['h']})")

    # 3. Aristas: ortogonales, extremos en el borde, sin atravesar cajas
    segmentos = []
    for k, a in enumerate(nv["aristas"]):
        pts = [tuple(p) for p in a["pts"]]
        etiqueta = f"{a['de']}→{a['a']}"
        if not en_borde(pts[0], nodos[a["de"]]):
            errores.append(f"{nombre}: {etiqueta} no sale del borde de '{a['de']}'")
        if not en_borde(pts[-1], nodos[a["a"]]):
            errores.append(f"{nombre}: {etiqueta} no llega al borde de '{a['a']}'")
        for p, q in zip(pts, pts[1:]):
            if p[0] != q[0] and p[1] != q[1]:
                errores.append(f"{nombre}: {etiqueta} tiene un tramo diagonal {p}→{q}")
                continue
            segmentos.append((k, (p, q)))
            for i, r in cajas.items():
                if segmento_toca_rect(p, q, r):
                    errores.append(f"{nombre}: {etiqueta} atraviesa '{i}'")

    # 4. Cruces entre aristas distintas
    for i, (ka, sa) in enumerate(segmentos):
        for kb, sb in segmentos[i + 1:]:
            if ka != kb and se_cruzan(sa, sb):
                errores.append(f"{nombre}: se cruzan {nv['aristas'][ka]['de']}→{nv['aristas'][ka]['a']} "
                               f"y {nv['aristas'][kb]['de']}→{nv['aristas'][kb]['a']}")

    # 5. Etiquetas
    etiquetas = []
    for k, a in enumerate(nv["aristas"]):
        if a.get("texto"):
            etiquetas.append((k, a["texto"], rect_etiqueta(a["texto"], a["tx"], a["ty"], a.get("anclaje", "middle"))))
    limite = nv.get("limite")
    if limite and limite.get("texto"):
        etiquetas.append((-1, limite["texto"], rect_etiqueta(limite["texto"], limite["tx"], limite["ty"], limite.get("anclaje", "start"))))
    bordes_limite = []
    if limite:
        x0, y0, x1, y1 = limite["x"], limite["y"], limite["x"] + limite["w"], limite["y"] + limite["h"]
        bordes_limite = [((x0, y0), (x1, y0)), ((x0, y1), (x1, y1)), ((x0, y0), (x0, y1)), ((x1, y0), (x1, y1))]
    for i, (k, t, r) in enumerate(etiquetas):
        for nid, c in cajas.items():
            if solapan(r, c, 2):
                errores.append(f"{nombre}: la etiqueta '{t}' tapa a '{nid}'")
        for kb, (p, q) in segmentos:
            if kb != k and segmento_toca_rect(p, q, r, encoger=0):
                errores.append(f"{nombre}: la etiqueta '{t}' tapa la línea {nv['aristas'][kb]['de']}→{nv['aristas'][kb]['a']}")
        for p, q in bordes_limite:
            if segmento_toca_rect(p, q, r, encoger=-2):
                errores.append(f"{nombre}: la etiqueta '{t}' toca el borde del límite")
        for _, t2, r2 in etiquetas[i + 1:]:
            if solapan(r, r2, 2):
                errores.append(f"{nombre}: las etiquetas '{t}' y '{t2}' se solapan")
        if r[0] < 0 or r[2] > nv["w"]:
            errores.append(f"{nombre}: la etiqueta '{t}' se sale del marco")

    # 6. Las cajas de dentro no tocan el borde del límite
    if limite:
        for nid, c in cajas.items():
            for p, q in bordes_limite:
                if segmento_toca_rect(p, q, c, encoger=-6):
                    errores.append(f"{nombre}: '{nid}' está pegada al borde del límite")

if errores:
    print(f"{len(errores)} problema(s):")
    for e in errores:
        print("  -", e)
    sys.exit(1)
total_n = sum(len(nv["nodos"]) for nv in modelo["niveles"])
total_a = sum(len(nv["aristas"]) for nv in modelo["niveles"])
print(f"OK: {len(modelo['niveles'])} niveles, {total_n} elementos y {total_a} líneas sin solapes ni cruces.")
