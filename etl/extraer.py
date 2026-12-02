"""Extrae: descarga los archivos de yokaidex y los lee como datos.

Los archivos son JavaScript («const yokais = [...]; export default yokais;»), pero NO se ejecutan:
se recorta el arreglo y se lee como texto con json5 (que acepta comillas simples y claves sin comillas).
"""
import urllib.request
from pathlib import Path

import json5

from etl import fuentes

CACHE = Path(__file__).resolve().parent / "cache"


def descargar(juego: str) -> str:
    """Devuelve el texto del archivo del juego; la primera vez lo baja de GitHub y lo guarda en etl/cache."""
    CACHE.mkdir(exist_ok=True)
    archivo = CACHE / f"{juego}-{fuentes.COMMIT[:7]}.js"
    if not archivo.exists():
        with urllib.request.urlopen(fuentes.url(juego), timeout=60) as r:
            archivo.write_bytes(r.read())
    return archivo.read_text(encoding="utf-8", errors="replace")


def leer_js(texto: str) -> list[dict]:
    """Saca el arreglo [ ... ] del archivo JS y lo convierte en una lista de diccionarios."""
    inicio, fin = texto.index("["), texto.rindex("]")
    datos = json5.loads(texto[inicio:fin + 1])
    if not isinstance(datos, list):
        raise ValueError("se esperaba un arreglo de Yo-kai")
    return datos


def extraer() -> dict[str, list[dict]]:
    return {juego: leer_js(descargar(juego)) for juego in fuentes.JUEGOS}
