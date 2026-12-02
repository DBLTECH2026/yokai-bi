"""Imágenes: busca la imagen de cada Yo-kai en la Yo-kai Watch Wiki (Fandom) por su nombre.

Las imágenes de yokaidex (Cloudinary) ya no existen. La wiki responde 50 nombres por consulta y devuelve
la miniatura de cada página. No se descarga ninguna imagen: el navegador la muestra desde la wiki.
Las imágenes son © Level-5 y se usan solo con fines académicos, con su crédito.
"""
import json
import urllib.parse
import urllib.request
from pathlib import Path

API = "https://yokaiwatch.fandom.com/api.php"
CACHE = Path(__file__).resolve().parent / "cache" / "imagenes-wiki.json"
AGENTE = "yokai-bi-etl/1.0 (proyecto academico)"


def _consultar(nombres: list[str]) -> dict[str, str | None]:
    params = urllib.parse.urlencode({
        "action": "query", "titles": "|".join(nombres), "prop": "pageimages", "pithumbsize": 200,
        "redirects": 1, "format": "json", "formatversion": 2,
    })
    pedido = urllib.request.Request(f"{API}?{params}", headers={"User-Agent": AGENTE})
    with urllib.request.urlopen(pedido, timeout=60) as r:
        q = json.load(r)["query"]
    cambio = {x["from"]: x["to"] for x in q.get("normalized", []) + q.get("redirects", [])}
    paginas = {p["title"]: (p.get("thumbnail") or {}).get("source") for p in q.get("pages", [])}
    salida = {}
    for n in nombres:
        titulo = cambio.get(n, n)
        titulo = cambio.get(titulo, titulo)
        salida[n] = paginas.get(titulo)
    return salida


def buscar(nombres: list[str]) -> dict[str, str | None]:
    """Nombre → URL de la imagen (o None). Lo ya consultado se guarda en etl/cache."""
    guardado = json.loads(CACHE.read_text(encoding="utf-8")) if CACHE.exists() else {}
    faltan = sorted({n for n in nombres if n and n not in guardado})
    for i in range(0, len(faltan), 50):
        guardado.update(_consultar(faltan[i:i + 50]))
    CACHE.parent.mkdir(exist_ok=True)
    CACHE.write_text(json.dumps(guardado, ensure_ascii=False, indent=1), encoding="utf-8")
    return {n: guardado.get(n) for n in nombres}
