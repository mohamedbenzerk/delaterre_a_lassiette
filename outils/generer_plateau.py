#!/usr/bin/env python3
"""
Génère le décor du plateau « De la terre à l'assiette » (version 2).

Sorties pour le jeu (dossier donné en argument) :
  tileset.png        tuiles 40 x 40 du décor (tile mapping, sans doublons)
  carte_plateau.txt  grille 32 x 18 des numéros de tuiles
  parcours.txt       cases du parcours : zone;index;x;y;type;parametre (+ repos des monstres)
Sorties pour vérifier (dossier outils/apercu) :
  fond_plateau.png   décor complet 1280 x 720 (pour les diapos)
  apercu.png         décor + cases numérotées, pour vérifier la mise en page

Usage : python3 outils/generer_plateau.py delaterre_a_lassiette/src/resources/tilemap
Icônes du décor : Noto Emoji de Google (dossier outils/icones_decor, voir resources/LICENCES.txt).
Police des panneaux : Fredoka (licence OFL), prise dans src/resources/polices.
"""
import math, os, random, sys
import numpy as np
import cairocffi as cairo
import cv2
from PIL import Image, ImageDraw, ImageFont

ICI = os.path.dirname(os.path.abspath(__file__))
ICONES = os.path.join(ICI, "icones_decor")
POLICE = os.path.join(ICI, "..", "delaterre_a_lassiette", "src", "resources", "polices", "Fredoka-SemiBold.ttf")
L, H = 1280, 720
TUILE = 40
rng = random.Random(7)

# ------------------------------------------------------------------ parcours
# Points de contrôle du chemin (spline de Catmull-Rom), découpés par zone.
FERME_PTS = [(95, 560), (225, 578), (355, 548), (415, 470), (350, 405), (220, 398),
             (110, 362), (92, 272), (165, 208), (285, 216), (385, 178), (452, 128)]
ROUTE_PTS = [(452, 128), (548, 118), (628, 162), (652, 262), (612, 352), (598, 442),
             (652, 526), (748, 542), (812, 478), (800, 388), (790, 300), (842, 232), (912, 214)]
CUISINE_PTS = [(912, 214), (998, 206), (1100, 200), (1192, 226), (1214, 306), (1146, 360),
               (1042, 360), (978, 422), (1000, 498), (1098, 532), (1190, 492)]

FERME = ["DEPART;-", "INGREDIENT;CAROTTE", "INGREDIENT;POMME_DE_TERRE", "PIOCHE;-",
         "INGREDIENT;TOMATE", "SIMPLE;-", "INGREDIENT;OIGNON", "EVENEMENT;BOUE",
         "INGREDIENT;BLE", "INGREDIENT;COURGETTE", "EVENEMENT;RACCOURCI", "INGREDIENT;BOEUF",
         "SIMPLE;-", "INGREDIENT;POULET", "PIOCHE;-", "INGREDIENT;AGNEAU", "GRANGE;-"]
ROUTE = ["SIMPLE;-", "SIMPLE;-", "EVENEMENT;BOUCHON", "PIOCHE;-", "SIMPLE;-",
         "EVENEMENT;STATION", "SIMPLE;-", "EVENEMENT;RACCOURCI", "SIMPLE;-", "EVENEMENT;BOUCHON",
         "EVENEMENT;BOUE", "SIMPLE;-", "SIMPLE;-"]
CUISINE = ["SIMPLE;ENTREE", "SIMPLE;LAVER", "SIMPLE;-", "PIOCHE;-", "SIMPLE;COUPER",
           "EVENEMENT;BOUE", "SIMPLE;-", "SIMPLE;CUIRE", "EVENEMENT;STATION", "SIMPLE;-",
           "SIMPLE;DRESSER", "ARRIVEE;ASSIETTE"]
MONSTRES = [("SANGLIER", "FERME", 205, 300), ("TEMPETE", "ROUTE", 712, 318),
            ("RAT", "CUISINE", 1128, 574)]


def catmull(points, pas=2.0):
    """Points serrés le long d'une spline de Catmull-Rom passant par les points de contrôle."""
    p = [points[0]] + points + [points[-1]]
    out = []
    for i in range(1, len(p) - 2):
        p0, p1, p2, p3 = map(np.array, (p[i - 1], p[i], p[i + 1], p[i + 2]))
        d = np.linalg.norm(p2 - p1)
        n = max(2, int(d / pas))
        for k in range(n):
            t = k / n
            t2, t3 = t * t, t * t * t
            q = 0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2
                       + (-p0 + 3 * p1 - 3 * p2 + p3) * t3)
            out.append(q)
    out.append(np.array(points[-1], dtype=float))
    return np.array(out)


def echantillonner(courbe, n):
    """n points régulièrement espacés (au milieu de n intervalles égaux)."""
    seg = np.linalg.norm(np.diff(courbe, axis=0), axis=1)
    cum = np.concatenate([[0], np.cumsum(seg)])
    total = cum[-1]
    pts = []
    for k in range(n):
        s = (k + 0.5) * total / n
        i = np.searchsorted(cum, s) - 1
        i = max(0, min(i, len(seg) - 1))
        t = (s - cum[i]) / seg[i] if seg[i] > 0 else 0
        pts.append(courbe[i] + t * (courbe[i + 1] - courbe[i]))
    return pts, total / n


# ------------------------------------------------------------------ outils de dessin
def surface():
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, L, H)
    return s, cairo.Context(s)


def vers_np(s):
    """Surface cairo (BGRA prémultiplié) -> tableau RGBA float [0,1] non prémultiplié."""
    a = np.ndarray((H, L, 4), np.uint8, buffer=s.get_data()).copy().astype(np.float32) / 255
    alpha = a[..., 3:4]
    rgb = np.where(alpha > 0, a[..., :3] / np.maximum(alpha, 1e-6), 0)
    return np.concatenate([rgb[..., ::-1], alpha], axis=2)


def poser(fond, calque):
    """Compose un calque RGBA sur le fond RGB (opérateur « over »)."""
    a = calque[..., 3:4]
    fond[...] = fond * (1 - a) + calque[..., :3] * a


def ombre(calque, flou=9, dx=4, dy=6, force=0.35):
    """Ombre douce d'un calque (flou gaussien de l'alpha, décalé)."""
    a = calque[..., 3]
    a = cv2.GaussianBlur(a, (0, 0), flou)
    m = np.float32([[1, 0, dx], [0, 1, dy]])
    a = cv2.warpAffine(a, m, (L, H))
    out = np.zeros((H, L, 4), np.float32)
    out[..., 3] = a * force
    out[..., :3] = (0.12, 0.16, 0.08)
    return out


def bruit(echelle, graine, octaves=4):
    """Bruit doux (somme d'octaves de bruit agrandi), valeurs ~[0,1]."""
    r = np.random.RandomState(graine)
    total = np.zeros((H, L), np.float32)
    amp, somme = 1.0, 0.0
    for o in range(octaves):
        e = max(2, int(echelle / (2 ** o)))
        petit = r.rand(H // e + 3, L // e + 3).astype(np.float32)
        grand = cv2.resize(petit, ((L // e + 3) * e, (H // e + 3) * e), interpolation=cv2.INTER_CUBIC)
        total += amp * grand[:H, :L]
        somme += amp
        amp *= 0.5
    return total / somme


def _lisse(r, sigma):
    """Bruit périodique (filtré par FFT) de moyenne 0 et d'écart-type 1."""
    b = r.rand(TUILE, TUILE).astype(np.float32)
    k = np.fft.fftfreq(TUILE)
    g = np.exp(-(k[:, None] ** 2 + k[None, :] ** 2) * (2 * math.pi * sigma) ** 2 / 2)
    v = np.real(np.fft.ifft2(np.fft.fft2(b) * g))
    return (v - v.mean()) / (v.std() + 1e-6)


_COMMUN = None


def herbe_periodique(graine):
    """Tuile d'herbe 40 x 40 : même bordure pour toutes les variantes (pas de raccord visible),
    seul le centre change d'une variante à l'autre."""
    global _COMMUN
    if _COMMUN is None:
        rc = np.random.RandomState(99)
        _COMMUN = 0.6 * _lisse(rc, 4) + 0.4 * _lisse(rc, 1)
    r = np.random.RandomState(100 + graine)
    propre = 0.6 * _lisse(r, 4) + 0.4 * _lisse(r, 1)
    u = np.sin(np.pi * (np.arange(TUILE) + 0.5) / TUILE) ** 2
    fenetre = (u[:, None] * u[None, :]).astype(np.float32)
    v = 0.03 * (_COMMUN + fenetre * (propre - _COMMUN))
    base = np.array(hexa("#97C75F"), np.float32)
    t = np.clip(base[None, None, :] * (1 + v[..., None]), 0, 1)
    for _ in range(4):
        x, y = r.randint(8, TUILE - 8), r.randint(8, TUILE - 8)
        for k in range(4):
            t[y - k, x + k // 2] *= 0.88
    return t


def hexa(c):
    c = c.lstrip("#")
    return tuple(int(c[i:i + 2], 16) / 255 for i in (0, 2, 4))


_cache = {}


def icone(nom, taille):
    cle = (nom, taille)
    if cle not in _cache:
        im = Image.open(os.path.join(ICONES, nom + ".png")).convert("RGBA")
        im = im.resize((taille, taille), Image.LANCZOS)
        _cache[cle] = np.asarray(im).astype(np.float32) / 255
    return _cache[cle]


def coller_icone(calque, nom, cx, cy, taille, angle=0):
    """Colle une icône (centre cx, cy) dans un calque RGBA float."""
    ic = icone(nom, taille)
    if angle:
        m = cv2.getRotationMatrix2D((taille / 2, taille / 2), angle, 1)
        ic = cv2.warpAffine(ic, m, (taille, taille))
    x0, y0 = int(cx - taille / 2), int(cy - taille / 2)
    x1, y1 = x0 + taille, y0 + taille
    sx0, sy0 = max(0, -x0), max(0, -y0)
    sx1, sy1 = taille - max(0, x1 - L), taille - max(0, y1 - H)
    if sx1 <= sx0 or sy1 <= sy0:
        return
    zone = calque[y0 + sy0:y0 + sy1, x0 + sx0:x0 + sx1]
    src = ic[sy0:sy1, sx0:sx1]
    a = src[..., 3:4]
    zone[..., :3] = zone[..., :3] * (1 - a) + src[..., :3] * a
    zone[..., 3:4] = zone[..., 3:4] * (1 - a) + a


def vide():
    return np.zeros((H, L, 4), np.float32)


def trace_courbe(ctx, courbe):
    ctx.move_to(*courbe[0])
    for p in courbe[1:]:
        ctx.line_to(*p)


def rond_rect(ctx, x, y, w, h, r):
    ctx.new_sub_path()
    ctx.arc(x + w - r, y + r, r, -math.pi / 2, 0)
    ctx.arc(x + w - r, y + h - r, r, 0, math.pi / 2)
    ctx.arc(x + r, y + h - r, r, math.pi / 2, math.pi)
    ctx.arc(x + r, y + r, r, math.pi, 3 * math.pi / 2)
    ctx.close_path()


def objet(fond, nom, cx, cy, taille, angle=0, ombre_sol=True):
    """Icône posée au sol avec une ombre douce en ellipse."""
    if ombre_sol:
        s, ctx = surface()
        ctx.save()
        ctx.translate(cx + taille * 0.08, cy + taille * 0.40)
        ctx.scale(taille * 0.42, taille * 0.13)
        ctx.arc(0, 0, 1, 0, 2 * math.pi)
        ctx.restore()
        ctx.set_source_rgba(0.1, 0.15, 0.05, 0.30)
        ctx.fill()
        c = vers_np(s)
        c[..., 3] = cv2.GaussianBlur(c[..., 3], (0, 0), 3)
        poser(fond, c)
    c = vide()
    coller_icone(c, nom, cx, cy, taille, angle)
    poser(fond, c)


# ------------------------------------------------------------------ décor
def dessiner_decor(courbe_ferme, courbe_route, courbe_cuisine):
    fond = np.zeros((H, L, 3), np.float32)

    # 1. Herbe : 4 tuiles d'herbe « raccordables » (motif périodique de 40 px) posées au hasard,
    #    pour que le tile mapping réutilise les mêmes tuiles partout où il n'y a que de l'herbe.
    variantes = [herbe_periodique(g) for g in range(4)]
    for j in range(H // TUILE):
        for i in range(L // TUILE):
            fond[j * TUILE:(j + 1) * TUILE, i * TUILE:(i + 1) * TUILE] = variantes[rng.randrange(4)]

    # 2. Rivière (sous la route, traversée par un pont)
    riv = catmull([(738, -40), (730, 90), (714, 230), (706, 360), (704, 450), (700, 560), (684, 660), (690, 770)], 2)
    s, ctx = surface()
    ctx.set_line_cap(cairo.LINE_CAP_ROUND)
    ctx.set_line_join(cairo.LINE_JOIN_ROUND)
    trace_courbe(ctx, riv)
    ctx.set_source_rgb(*hexa("#E7D7A5")); ctx.set_line_width(74); ctx.stroke_preserve()
    ctx.set_source_rgb(*hexa("#4FB3E8")); ctx.set_line_width(56); ctx.stroke_preserve()
    ctx.set_source_rgb(*hexa("#6CC6F0")); ctx.set_line_width(34); ctx.stroke()
    ctx.set_line_cap(cairo.LINE_CAP_ROUND)
    for (rx, ry, sc) in [(705, 445, 1.0)]:
        for coul, ax, ay in [("#E7D7A5", 66, 54), ("#4FB3E8", 57, 45), ("#6CC6F0", 44, 33)]:
            ctx.save(); ctx.translate(rx, ry); ctx.scale(ax, ay); ctx.arc(0, 0, 1, 0, 2 * math.pi); ctx.restore()
            ctx.set_source_rgb(*hexa(coul)); ctx.fill()
    c = vers_np(s)
    poser(fond, c)
    # reflets
    s, ctx = surface()
    for k in range(40):
        i = rng.randrange(20, len(riv) - 20)
        x, y0 = riv[i]
        ctx.move_to(x - 8 + rng.uniform(-12, 12), y0 + rng.uniform(-10, 10))
        ctx.rel_line_to(rng.uniform(8, 16), 0)
    ctx.set_source_rgba(1, 1, 1, 0.55); ctx.set_line_width(2.2); ctx.set_line_cap(cairo.LINE_CAP_ROUND)
    ctx.stroke()
    poser(fond, vers_np(s))

    # 3. Champs de la ferme (rangées de cultures) et enclos
    champs = [  # x, y, w, h, couleur sol, couleur rangée, angle
        (150, 440, 210, 70, "#C8A165", "#7CB342"),
        (40, 400, 52, 120, "#D9B45A", "#F2D16B"),
        (150, 245, 150, 72, "#B88A55", "#8BC34A"),
        (300, 250, 120, 70, "#E2BE5C", "#F6DC7A"),
    ]
    s, ctx = surface()
    for x, y0, w, h, sol, rang in champs:
        rond_rect(ctx, x, y0, w, h, 14)
        ctx.set_source_rgb(*hexa(sol)); ctx.fill()
    calque = vers_np(s)
    poser(fond, ombre(calque, 6, 2, 4, 0.30))
    poser(fond, calque)
    s, ctx = surface()
    for x, y0, w, h, sol, rang in champs:
        ctx.save(); rond_rect(ctx, x, y0, w, h, 14); ctx.clip()
        horiz = w >= h
        n = int((h if horiz else w) / 12)
        for k in range(n + 1):
            if horiz:
                yy = y0 + 6 + k * 12
                ctx.move_to(x, yy); ctx.line_to(x + w, yy)
            else:
                xx = x + 6 + k * 12
                ctx.move_to(xx, y0); ctx.line_to(xx, y0 + h)
        ctx.set_source_rgb(*hexa(rang)); ctx.set_line_width(5); ctx.set_line_cap(cairo.LINE_CAP_ROUND)
        ctx.set_dash([7, 5]); ctx.stroke(); ctx.set_dash([])
        ctx.restore()
    poser(fond, vers_np(s))

    # 4. Mare de la ferme
    s, ctx = surface()
    ctx.save(); ctx.translate(300, 645); ctx.scale(120, 42); ctx.arc(0, 0, 1, 0, 2 * math.pi); ctx.restore()
    ctx.set_source_rgb(*hexa("#E7D7A5")); ctx.fill()
    ctx.save(); ctx.translate(300, 646); ctx.scale(108, 34); ctx.arc(0, 0, 1, 0, 2 * math.pi); ctx.restore()
    ctx.set_source_rgb(*hexa("#5BBDEB")); ctx.fill()
    poser(fond, vers_np(s))

    # 5. Bâtiment de la cuisine : sol carrelé, murs, plans de travail
    kx, ky, kw, kh = 872, 112, 396, 486
    s, ctx = surface()
    rond_rect(ctx, kx, ky, kw, kh, 26)
    ctx.set_source_rgb(*hexa("#8D5A3B")); ctx.fill()
    murs = vers_np(s)
    poser(fond, ombre(murs, 12, 6, 10, 0.45))
    poser(fond, murs)
    s, ctx = surface()
    rond_rect(ctx, kx + 14, ky + 14, kw - 28, kh - 28, 16)
    ctx.clip()
    ctx.set_source_rgb(*hexa("#FBEFD9")); ctx.paint()
    for i in range(L // TUILE):
        for j in range(H // TUILE):
            if (i + j) % 2 == 0:
                ctx.rectangle(i * TUILE, j * TUILE, TUILE, TUILE)
    ctx.set_source_rgb(*hexa("#F1C9A5")); ctx.fill()
    poser(fond, vers_np(s))
    # plans de travail (bord haut et bord droit)
    s, ctx = surface()
    for (x, y0, w, h) in [(kx + 14, ky + 14, kw - 28, 40), (kx + kw - 40, ky + 14, 26, kh - 28),
                          (kx + 14, ky + kh - 54, 150, 40)]:
        rond_rect(ctx, x, y0, w, h, 8)
        ctx.set_source_rgb(*hexa("#B07A52")); ctx.fill_preserve()
        ctx.set_source_rgb(*hexa("#7A4E31")); ctx.set_line_width(3); ctx.stroke()
    poser(fond, vers_np(s))
    for nom, x, y0, tl in [("cuire", 1010, 136, 30), ("laver", 1110, 136, 30), ("couper", 1180, 136, 28),
                           ("tajine", 960, 136, 30), ("fromage", 1241, 400, 22), ("tomate", 1241, 460, 20),
                           ("pomme", 1241, 520, 20), ("panier", 935, 570, 30), ("herbe", 990, 570, 28)]:
        objet(fond, nom, x, y0, tl, ombre_sol=False)
    # trou de souris (repos du Rat) dans le mur du bas
    s, ctx = surface()
    ctx.move_to(1108, 598); ctx.line_to(1108, 584); ctx.arc(1128, 584, 20, math.pi, 2 * math.pi)
    ctx.line_to(1148, 598); ctx.close_path()
    ctx.set_source_rgb(*hexa("#3E2723")); ctx.fill()
    poser(fond, vers_np(s))
    # porte de la cuisine (ouverture dans le mur, côté route)
    s, ctx = surface()
    ctx.rectangle(kx - 2, 185, 18, 64)
    ctx.set_source_rgb(*hexa("#FBEFD9")); ctx.fill()
    poser(fond, vers_np(s))

    # 6. Chemins : terre (ferme), route goudronnée, tapis (cuisine)
    def chemin(courbe, couleurs, largeurs):
        s, ctx = surface()
        ctx.set_line_cap(cairo.LINE_CAP_ROUND)
        ctx.set_line_join(cairo.LINE_JOIN_ROUND)
        for coul, larg in zip(couleurs, largeurs):
            trace_courbe(ctx, courbe)
            ctx.set_source_rgb(*hexa(coul)); ctx.set_line_width(larg); ctx.stroke()
        return vers_np(s)

    c = chemin(courbe_ferme, ["#B98E57", "#E3C48C"], [78, 66])
    poser(fond, ombre(c, 5, 0, 3, 0.25))
    poser(fond, c)
    # cailloux sur le chemin de terre
    s, ctx = surface()
    for k in range(160):
        i = rng.randrange(len(courbe_ferme))
        x, y0 = courbe_ferme[i]
        ctx.arc(x + rng.uniform(-26, 26), y0 + rng.uniform(-26, 26), rng.uniform(1.2, 2.6), 0, 2 * math.pi)
        ctx.new_sub_path()
    ctx.set_source_rgba(*hexa("#B08550"), 0.7); ctx.fill()
    poser(fond, vers_np(s))

    # pont : tronçon de route au-dessus de la rivière (planches dessous, rambardes de chaque côté)
    proches = [i for i, p in enumerate(courbe_route) if np.min(np.hypot(*(riv - p).T)) < 30]
    troncon = None
    if proches:
        i0, i1 = max(min(proches) - 18, 0), min(max(proches) + 18, len(courbe_route) - 1)
        troncon = courbe_route[i0:i1 + 1]
        s, ctx = surface()
        ctx.set_line_cap(cairo.LINE_CAP_BUTT)
        trace_courbe(ctx, troncon)
        ctx.set_source_rgb(*hexa("#8D6E63")); ctx.set_line_width(104); ctx.stroke()
        trace_courbe(ctx, troncon)
        ctx.set_source_rgb(*hexa("#BC9A7E")); ctx.set_line_width(96); ctx.set_dash([4, 6]); ctx.stroke()
        ctx.set_dash([])
        c = vers_np(s)
        poser(fond, ombre(c, 4, 3, 6, 0.45))
        poser(fond, c)

    c = chemin(courbe_route, ["#E9E3D3", "#59656D"], [82, 70])
    poser(fond, ombre(c, 5, 0, 3, 0.30))
    poser(fond, c)
    s, ctx = surface()
    trace_courbe(ctx, courbe_route)
    ctx.set_dash([16, 14]); ctx.set_line_width(4)
    ctx.set_source_rgba(1, 0.92, 0.55, 0.95); ctx.stroke()
    poser(fond, vers_np(s))

    if troncon is not None:
        d = np.gradient(troncon, axis=0)
        nrm = np.stack([-d[:, 1], d[:, 0]], axis=1)
        nrm /= np.maximum(np.linalg.norm(nrm, axis=1, keepdims=True), 1e-6)
        s, ctx = surface()
        ctx.set_line_cap(cairo.LINE_CAP_ROUND)
        for sgn in (-1, 1):
            bord = troncon + sgn * 47 * nrm
            trace_courbe(ctx, bord)
            ctx.set_source_rgb(*hexa("#6D4C41")); ctx.set_line_width(7); ctx.stroke()
            trace_courbe(ctx, bord)
            ctx.set_source_rgb(*hexa("#A1887F")); ctx.set_line_width(3.5); ctx.stroke()
            for k in range(0, len(bord), 12):
                ctx.arc(bord[k][0], bord[k][1], 4.5, 0, 2 * math.pi); ctx.new_sub_path()
            ctx.set_source_rgb(*hexa("#5D4037")); ctx.fill()
        c = vers_np(s)
        poser(fond, ombre(c, 2, 2, 3, 0.35))
        poser(fond, c)

    c = chemin(courbe_cuisine, ["#9E2A2B", "#C8473F"], [70, 60])
    poser(fond, ombre(c, 4, 0, 2, 0.25))
    poser(fond, c)
    s, ctx = surface()
    trace_courbe(ctx, courbe_cuisine)
    ctx.set_dash([3, 9]); ctx.set_line_width(46)
    ctx.set_source_rgba(1, 0.85, 0.6, 0.18); ctx.stroke()
    poser(fond, vers_np(s))

    # 8. Grange (bâtiment rouge dessiné) près de la sortie de la ferme
    s, ctx = surface()
    gx, gy = 380, 60
    ctx.move_to(gx, gy + 40); ctx.line_to(gx + 45, gy + 8); ctx.line_to(gx + 90, gy + 40); ctx.close_path()
    ctx.set_source_rgb(*hexa("#7B2D26")); ctx.fill()
    ctx.rectangle(gx + 6, gy + 38, 78, 56)
    ctx.set_source_rgb(*hexa("#C0392B")); ctx.fill()
    ctx.rectangle(gx + 28, gy + 58, 34, 36)
    ctx.set_source_rgb(*hexa("#F5E6CC")); ctx.fill()
    ctx.move_to(gx + 28, gy + 58); ctx.line_to(gx + 62, gy + 94)
    ctx.move_to(gx + 62, gy + 58); ctx.line_to(gx + 28, gy + 94)
    ctx.set_source_rgb(*hexa("#C0392B")); ctx.set_line_width(4); ctx.stroke()
    ctx.rectangle(gx + 36, gy + 24, 18, 12)
    ctx.set_source_rgb(*hexa("#F5E6CC")); ctx.fill()
    c = vers_np(s)
    poser(fond, ombre(c, 7, 6, 8, 0.4))
    poser(fond, c)

    # 9. Clôtures en bois autour de l'enclos des animaux
    s, ctx = surface()
    enclos = [(30, 600, 230, 600), (30, 600, 30, 700), (230, 600, 230, 700)]
    for x0, y0, x1, y1 in enclos:
        ctx.move_to(x0, y0); ctx.line_to(x1, y1)
        ctx.move_to(x0, y0 + 14 if y0 == y1 else y0); ctx.line_to(x1, y1 + 14 if y0 == y1 else y1)
    ctx.set_source_rgb(*hexa("#A1795A")); ctx.set_line_width(4); ctx.stroke()
    for x0, y0, x1, y1 in enclos:
        n = int(max(abs(x1 - x0), abs(y1 - y0)) / 26)
        for k in range(n + 1):
            x = x0 + (x1 - x0) * k / max(n, 1); y0b = y0 + (y1 - y0) * k / max(n, 1)
            rond_rect(ctx, x - 4, y0b - 8, 8, 28, 3)
    ctx.set_source_rgb(*hexa("#8B5E3C")); ctx.fill()
    c = vers_np(s)
    poser(fond, ombre(c, 3, 2, 3, 0.3))
    poser(fond, c)

    # 10. Objets et décor (icônes posées au sol)
    deco = [
        ("maison", 52, 520, 74), ("tracteur", 470, 560, 54), ("foin", 455, 365, 40), ("foin", 488, 395, 34),
        ("boeuf", 85, 650, 50), ("agneau", 150, 668, 42), ("cochon", 200, 640, 36), ("coq", 260, 560, 0),
        ("canard", 340, 650, 30), ("canard", 268, 636, 26),
        ("arbre", 30, 120, 64), ("sapin", 80, 170, 58), ("arbre", 30, 230, 56), ("sapin", 260, 120, 52),
        ("arbre", 140, 120, 60), ("arbre", 320, 130, 48), ("sapin", 500, 230, 50), ("arbre", 480, 290, 44),
        ("tournesol", 120, 236, 30), ("tournesol", 140, 300, 26), ("fleur", 420, 300, 22), ("tulipe", 30, 330, 24),
        ("champignon", 250, 330, 22), ("rocher", 400, 640, 34), ("herbe", 470, 470, 28),
        ("arbre", 845, 78, 50), ("sapin", 800, 160, 50), ("arbre", 600, 650, 50), ("sapin", 760, 640, 50),
        ("arbre", 840, 620, 46), ("rocher", 740, 400, 34), ("fleur", 520, 470, 22), ("tulipe", 530, 520, 22),
        ("arbre", 860, 400, 40), ("fleur", 700, 420, 22), ("buche", 860, 520, 34),
        ("sapin", 470, 660, 46), ("arbre", 640, 660, 40), ("herbe", 845, 330, 26), ("tulipe", 760, 330, 20),
    ]
    for nom, x, y0, tl in sorted(deco, key=lambda d: d[2]):
        if tl > 0:
            objet(fond, nom, x, y0, tl)

    # 11. Panneaux de zone (planches de bois avec texte)
    img = Image.fromarray((np.clip(fond, 0, 1) * 255).astype(np.uint8))
    img = panneau(img, "LA FERME", 245, 165)
    img = panneau(img, "LA ROUTE", 560, 60)
    img = panneau(img, "LA CUISINE", 1060, 262)
    fond = np.asarray(img).astype(np.float32) / 255

    return np.clip(fond, 0, 1)


def panneau(img, texte, cx, cy):
    police = ImageFont.truetype(POLICE, 20)
    calque = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(calque)
    x0, y0, x1, y1 = d.textbbox((0, 0), texte, font=police)
    w, h = x1 - x0 + 28, y1 - y0 + 16
    bx, by = cx - w // 2, cy - h // 2
    ombre_c = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(ombre_c).rounded_rectangle((bx + 3, by + 5, bx + w + 3, by + h + 5), 10, fill=(30, 20, 10, 110))
    arr = np.asarray(ombre_c).copy()
    arr[..., 3] = cv2.GaussianBlur(arr[..., 3], (0, 0), 3)
    img = Image.alpha_composite(img.convert("RGBA"), Image.fromarray(arr))
    d.rounded_rectangle((bx, by, bx + w, by + h), 10, fill=(161, 110, 72, 255), outline=(110, 70, 40, 255), width=3)
    d.text((bx + 14 - x0, by + 7 - y0), texte, font=police, fill=(255, 246, 225, 255))
    return Image.alpha_composite(img, calque).convert("RGB")


# ------------------------------------------------------------------ export
def decouper(img, dossier):
    """Découpe le décor en tuiles 40 x 40, retire les doublons : tileset + carte."""
    arr = np.asarray(img)
    tuiles, index, grille = [], {}, []
    for j in range(H // TUILE):
        ligne = []
        for i in range(L // TUILE):
            t = arr[j * TUILE:(j + 1) * TUILE, i * TUILE:(i + 1) * TUILE]
            cle = t.tobytes()
            if cle not in index:
                index[cle] = len(tuiles)
                tuiles.append(t)
            ligne.append(index[cle])
        grille.append(ligne)
    par_ligne = 20
    nl = (len(tuiles) + par_ligne - 1) // par_ligne
    ts = np.zeros((nl * TUILE, par_ligne * TUILE, 3), np.uint8)
    for k, t in enumerate(tuiles):
        ts[(k // par_ligne) * TUILE:(k // par_ligne + 1) * TUILE, (k % par_ligne) * TUILE:(k % par_ligne + 1) * TUILE] = t
    Image.fromarray(ts).save(os.path.join(dossier, "tileset.png"))
    with open(os.path.join(dossier, "carte_plateau.txt"), "w", encoding="utf-8") as f:
        f.write("# Décor du plateau : %d x %d tuiles de %d px (numéros de tuiles du tileset, %d par ligne)\n"
                % (L // TUILE, H // TUILE, TUILE, par_ligne))
        for ligne in grille:
            f.write(" ".join(str(v) for v in ligne) + "\n")
    return len(tuiles)


def main():
    dossier = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ICI, "sortie")
    os.makedirs(dossier, exist_ok=True)
    zones = [("FERME", FERME_PTS, FERME), ("ROUTE", ROUTE_PTS, ROUTE), ("CUISINE", CUISINE_PTS, CUISINE)]
    courbes, cases = [], []
    for zone, pts, types in zones:
        courbe = catmull(pts)
        courbes.append(courbe)
        pos, pas = echantillonner(courbe, len(types))
        print("%-8s %2d cases, espacement %.1f px" % (zone, len(types), pas))
        for k, (p, t) in enumerate(zip(pos, types)):
            cases.append((zone, k, int(round(p[0])), int(round(p[1])), t))
    # espacements entre zones
    for a, b in zip(cases, cases[1:]):
        d = math.hypot(a[2] - b[2], a[3] - b[3])
        if d < 56 or d > 92:
            print("  attention espacement %.0f entre %s%d et %s%d" % (d, a[0], a[1], b[0], b[1]))
    fond = dessiner_decor(*courbes)
    img = Image.fromarray((fond * 255).astype(np.uint8))
    apercus = os.path.join(ICI, "apercu")
    os.makedirs(apercus, exist_ok=True)
    img.save(os.path.join(apercus, "fond_plateau.png"))
    n = decouper(img, dossier)
    print("tuiles uniques :", n)
    with open(os.path.join(dossier, "parcours.txt"), "w", encoding="utf-8") as f:
        f.write("# zone;index;x;y;type;parametre  (x, y = centre de la case en pixels, plateau 1280 x 720)\n")
        for zone, k, x, y, t in cases:
            f.write("%s;%d;%d;%d;%s\n" % (zone, k, x, y, t))
        f.write("# MONSTRE;type;zone;x;y  (position de repos)\n")
        for typ, zone, x, y in MONSTRES:
            f.write("MONSTRE;%s;%s;%d;%d\n" % (typ, zone, x, y))
    # aperçu avec les cases
    ap = img.convert("RGBA")
    d = ImageDraw.Draw(ap)
    for zone, k, x, y, t in cases:
        coul = {"FERME": (250, 236, 200), "ROUTE": (210, 225, 240), "CUISINE": (255, 225, 205)}[zone]
        d.ellipse((x - 26, y - 26, x + 26, y + 26), fill=coul + (255,), outline=(255, 255, 255, 255), width=4)
        d.text((x - 8, y - 6), str(k), fill=(60, 40, 20, 255))
    for typ, zone, x, y in MONSTRES:
        d.ellipse((x - 20, y - 20, x + 20, y + 20), outline=(200, 0, 0, 255), width=3)
    ap.convert("RGB").save(os.path.join(apercus, "apercu.png"))


if __name__ == "__main__":
    main()
