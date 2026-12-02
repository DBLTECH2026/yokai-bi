"""Corta la voz de cada integrante en un audio por escena, alineando su transcripción con el guion.

Uso:  python video/alinear.py      (antes: python video/transcribir.py)
Entrada: video/voz/<quien>.wav y <quien>.palabras.json
Salida:  video/voz/NN.wav (una por escena) y video/voz/escenas.json (inicio, fin y palabras de cada escena)
"""
import difflib
import json
import re
import subprocess
import unicodedata
from pathlib import Path

AQUI = Path(__file__).resolve().parent
VOZ = AQUI / "voz"
GUION = json.loads((AQUI / "guion.json").read_text(encoding="utf-8"))["escenas"]


def normal(palabra: str) -> str:
    p = unicodedata.normalize("NFKD", palabra.lower())
    p = "".join(c for c in p if not unicodedata.combining(c))
    return re.sub(r"[^a-z0-9]", "", p)


def tokens(texto: str) -> list[str]:
    return [t for t in (normal(x) for x in texto.split()) if t]


def duracion(audio: Path) -> float:
    return float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0",
                                 str(audio)], capture_output=True, text=True).stdout)


def alinear(quien: str) -> list[dict]:
    escenas = [e for e in GUION if e["quien"] == quien]
    dichas = json.loads((VOZ / f"{quien}.palabras.json").read_text(encoding="utf-8"))
    oidas = [normal(w["p"]) for w in dichas]
    guion, escena_de = [], []
    for e in escenas:
        for t in tokens(e["leer"]):
            guion.append(t)
            escena_de.append(e["id"])
    pareja = {}
    for b in difflib.SequenceMatcher(None, guion, oidas, autojunk=False).get_matching_blocks():
        for k in range(b.size):
            pareja[b.a + k] = b.b + k

    # Inicio de cada escena: la primera escena empieza en la primera palabra dicha (puede improvisar
    # una entrada); las demás, en el primer acierto corregido por las palabras del guion que lo preceden,
    # retrocediendo hasta el inicio de la oración (el integrante a veces agrega «De ahí pasamos a…»).
    inicios = {escenas[0]["id"]: 0}
    for e in escenas[1:]:
        indices = [i for i, s in enumerate(escena_de) if s == e["id"]]
        i_guion = next(i for i in indices if i in pareja)
        j = max(0, pareja[i_guion] - (i_guion - indices[0]))
        tope = max(inicios.values()) + 1
        k = j
        while k > tope and j - k < 12 and not dichas[k - 1]["p"].endswith((".", "?", "!")):
            k -= 1
        inicios[e["id"]] = k if k > tope and dichas[k - 1]["p"].endswith((".", "?", "!")) else j

    audio = VOZ / f"{quien}.wav"
    total = duracion(audio)
    salida = []
    ids = [e["id"] for e in escenas]
    for n, eid in enumerate(ids):
        j0 = inicios[eid]
        j1 = inicios[ids[n + 1]] if n + 1 < len(ids) else len(dichas)
        t0 = max(0.0, dichas[j0]["t0"] - 0.25)
        t1 = dichas[j1 - 1]["t1"] + 0.35
        if n + 1 < len(ids):
            t1 = min(t1, dichas[j1]["t0"] - 0.05)
        t1 = min(t1, total)
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", f"{t0:.2f}", "-to", f"{t1:.2f}", "-i", str(audio),
                        "-ac", "1", "-ar", "48000", str(VOZ / f"{eid:02d}.wav")], check=True)
        palabras = [{"t0": round(w["t0"] - t0, 2), "t1": round(w["t1"] - t0, 2), "p": w["p"]} for w in dichas[j0:j1]]
        salida.append({"id": eid, "quien": quien, "inicio": round(t0, 2), "fin": round(t1, 2),
                       "duracion": round(t1 - t0, 2), "palabras": palabras})
        inicio_txt = " ".join(w["p"] for w in dichas[j0:j0 + 7])
        fin_txt = " ".join(w["p"] for w in dichas[max(j0, j1 - 5):j1])
        print(f"{eid:02d} {quien:8} {t0:6.1f} → {t1:6.1f} ({t1 - t0:5.1f} s)  «{inicio_txt}…{fin_txt}»")
    return salida


if __name__ == "__main__":
    todas = []
    for quien in ["luis", "alonso", "eduardo", "frank"]:
        todas += alinear(quien)
    todas.sort(key=lambda e: e["id"])
    (VOZ / "escenas.json").write_text(json.dumps(todas, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"Total de voz: {sum(e['duracion'] for e in todas):.1f} s")
