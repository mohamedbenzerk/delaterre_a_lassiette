#!/usr/bin/env python3
"""Fabrique les effets sonores du jeu (synthèse, aucun fichier extérieur) : WAV 22 050 Hz, 16 bits, mono."""
import os, sys, wave
import numpy as np

FE = 22050
rng = np.random.RandomState(3)


def t(duree):
    return np.arange(int(duree * FE)) / FE


def env(n, attaque=0.004, chute=8.0):
    x = np.arange(n) / FE
    a = np.clip(x / attaque, 0, 1)
    return a * np.exp(-x * chute)


def passe_bande(signal, bas, haut):
    f = np.fft.rfft(signal)
    fr = np.fft.rfftfreq(len(signal), 1 / FE)
    f[(fr < bas) | (fr > haut)] = 0
    return np.fft.irfft(f, len(signal))


def cloche(freq, duree, chute=6.0):
    x = t(duree)
    s = np.sin(2 * np.pi * freq * x) + 0.35 * np.sin(2 * np.pi * freq * 2.01 * x) + 0.12 * np.sin(2 * np.pi * freq * 3.02 * x)
    return s * env(len(x), 0.003, chute)


def toc(freq=1100, duree=0.05, bruit=0.6):
    x = t(duree)
    s = np.sin(2 * np.pi * freq * x) * np.exp(-x * 70)
    n = passe_bande(rng.randn(len(x)), 1500, 6000) * np.exp(-x * 120) * bruit
    return s + n


def placer(total, morceau, debut):
    i = int(debut * FE)
    fin = min(len(total), i + len(morceau))
    total[i:fin] += morceau[:fin - i]


def normaliser(s, crete=0.7):
    s = s - np.mean(s)
    m = np.max(np.abs(s)) or 1
    s = s / m * crete
    n = len(s)
    f = min(200, n // 4)
    s[:f] *= np.linspace(0, 1, f)
    s[-f:] *= np.linspace(1, 0, f)
    return s


def ecrire(dossier, nom, s, crete=0.7):
    s = normaliser(s, crete)
    with wave.open(os.path.join(dossier, nom + ".wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(FE)
        w.writeframes((s * 32767).astype("<i2").tobytes())


def main():
    dossier = sys.argv[1]
    os.makedirs(dossier, exist_ok=True)
    # dés qui roulent : chocs de plus en plus espacés
    s = np.zeros(int(1.0 * FE))
    instant = 0.0
    k = 0
    while instant < 0.92:
        placer(s, toc(rng.uniform(900, 1500), 0.05, 0.8) * rng.uniform(0.5, 1.0), instant)
        k += 1
        instant += 0.025 + 0.06 * (instant / 0.9) ** 1.5 + rng.uniform(0, 0.02)
    ecrire(dossier, "des", s, 0.6)
    # dé posé
    s = toc(700, 0.12, 0.5) + 0.6 * np.sin(2 * np.pi * 180 * t(0.12)) * np.exp(-t(0.12) * 40)
    ecrire(dossier, "de_pose", s, 0.55)
    # pas du pion : petit « pop »
    x = t(0.07)
    f = np.linspace(520, 820, len(x))
    s = np.sin(2 * np.pi * np.cumsum(f) / FE) * env(len(x), 0.002, 45)
    ecrire(dossier, "pas", s, 0.32)
    # ramasser : deux notes claires
    s = np.zeros(int(0.5 * FE))
    placer(s, cloche(1318.5, 0.35, 9), 0)
    placer(s, cloche(1975.5, 0.4, 8), 0.08)
    ecrire(dossier, "ramasser", s, 0.55)
    # carte : souffle
    x = t(0.35)
    n = rng.randn(len(x))
    s = np.zeros_like(n)
    for i, (b, h) in enumerate([(300, 1200), (800, 2500), (1500, 5000)]):
        part = passe_bande(n, b, h)
        s += part * np.sin(np.pi * np.clip((x / 0.35) * 1.0 - i * 0.12, 0, 1))
    ecrire(dossier, "carte", s, 0.45)
    # attaque : choc sourd
    x = t(0.3)
    f = np.linspace(140, 55, len(x))
    s = np.sin(2 * np.pi * np.cumsum(f) / FE) * env(len(x), 0.002, 12) + passe_bande(rng.randn(len(x)), 100, 2000) * np.exp(-x * 30) * 0.7
    ecrire(dossier, "attaque", s, 0.75)
    # monstre : grognement
    x = t(0.55)
    f = 85 + 12 * np.sin(2 * np.pi * 7 * x)
    phase = np.cumsum(f) / FE
    scie = 2 * (phase % 1) - 1
    s = passe_bande(scie + 0.3 * rng.randn(len(x)), 60, 900) * np.sin(np.pi * x / 0.55) ** 0.6
    ecrire(dossier, "monstre", s, 0.6)
    # bonus : arpège montant
    s = np.zeros(int(0.55 * FE))
    for i, fr in enumerate([1046.5, 1318.5, 1568.0, 2093.0]):
        placer(s, cloche(fr, 0.3, 10), i * 0.06)
    ecrire(dossier, "bonus", s, 0.5)
    # tour : carillon doux
    s = np.zeros(int(0.7 * FE))
    placer(s, cloche(784.0, 0.5, 5), 0)
    placer(s, cloche(1046.5, 0.55, 5), 0.12)
    ecrire(dossier, "tour", s, 0.45)
    # victoire : fanfare
    s = np.zeros(int(1.4 * FE))
    for i, fr in enumerate([523.3, 659.3, 784.0]):
        placer(s, cloche(fr, 0.3, 6), i * 0.13)
    for fr in [1046.5, 1318.5, 784.0, 523.3]:
        placer(s, cloche(fr, 0.95, 3), 0.42)
    ecrire(dossier, "victoire", s, 0.6)
    # clic
    ecrire(dossier, "clic", toc(1800, 0.03, 0.3), 0.35)
    # raté : deux notes qui descendent
    s = np.zeros(int(0.55 * FE))
    x = t(0.22)
    for i, fr in enumerate([392.0, 293.7]):
        tri = 2 * np.abs(2 * ((fr * x) % 1) - 1) - 1
        placer(s, tri * env(len(x), 0.005, 7), i * 0.2)
    ecrire(dossier, "rate", s, 0.4)


if __name__ == "__main__":
    main()
