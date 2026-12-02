"""Transcribe la voz de cada integrante con Whisper (local) y guarda cada palabra con su tiempo.

Uso:  python video/transcribir.py            (busca los audios en Desktop/.../Yokai BI/voces/<Nombre>/)
Salida: video/voz/<quien>.palabras.json y video/voz/<quien>.wav (copia en 48 kHz mono)
"""
import json
import subprocess
from pathlib import Path

import numpy as np
from faster_whisper import WhisperModel

AQUI = Path(__file__).resolve().parent
VOCES = Path.home() / "Desktop" / "Inteligencia de negocios" / "Yokai BI" / "voces"
SALIDA = AQUI / "voz"
CARPETAS = {"luis": "Luis", "alonso": "Alonso", "eduardo": "Eduardo", "frank": "Frank"}
PISTA = ("Yo-kai Watch, MongoDB, Spring Boot, Compass, pipeline, match, group, dashboard, DNS, VPS, Docker, "
         "Caddy, nginx, fetch, Chart.js, ETL, yokaidex, Level-5, Valiente, Robusta, Misteriosa, Gilgaros, "
         "Wildwood, countByJuego, yokai_bi, GitHub, mongosh, mongoimport")


def audio_de(quien: str) -> Path:
    archivos = [p for p in (VOCES / CARPETAS[quien]).iterdir()
                if p.suffix.lower() in {".mp3", ".ogg", ".opus", ".m4a", ".wav", ".aac", ".webm", ".mp4"}]
    if len(archivos) != 1:
        raise SystemExit(f"{quien}: se esperaba 1 audio en {VOCES / CARPETAS[quien]}, hay {len(archivos)}")
    return archivos[0]


def main():
    SALIDA.mkdir(exist_ok=True)
    modelo = WhisperModel("small", device="cpu", compute_type="int8")
    for quien in CARPETAS:
        audio = audio_de(quien)
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(audio), "-ac", "1", "-ar", "48000",
                        str(SALIDA / f"{quien}.wav")], check=True)
        # Se decodifica con ffmpeg (16 kHz, mono) para no depender de PyAV
        crudo = subprocess.run(["ffmpeg", "-v", "error", "-i", str(audio), "-ac", "1", "-ar", "16000",
                                "-f", "s16le", "-"], capture_output=True, check=True).stdout
        muestras = np.frombuffer(crudo, np.int16).astype(np.float32) / 32768.0
        segmentos, info = modelo.transcribe(muestras, language="es", word_timestamps=True, vad_filter=True,
                                            initial_prompt=PISTA)
        palabras = [{"t0": round(w.start, 2), "t1": round(w.end, 2), "p": w.word.strip()}
                    for s in segmentos for w in s.words]
        (SALIDA / f"{quien}.palabras.json").write_text(json.dumps(palabras, ensure_ascii=False), encoding="utf-8")
        print(f"{quien:8} {len(palabras):4} palabras · {info.duration:5.0f} s · {audio.name}", flush=True)


if __name__ == "__main__":
    main()
