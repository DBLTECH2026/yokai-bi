"""Transforma: convierte cada Yo-kai de yokaidex en un documento limpio, en español, listo para MongoDB.

Separa los LUGARES (zonas del mapa) de los MÉTODOS para conseguirlo (fusión, código QR, evolución,
Crank-a-kai, misiones…). Un Crank-a-kai que está dentro de una zona cuenta para las dos cosas.
"""
import re

from etl import fuentes
from etl.traducciones import COMIDAS, ELEMENTOS, STATS, TRIBUS, ZONAS

# Títulos de misiones de YW3 que vienen mezclados con los lugares
MISION = re.compile(r"[!?]|^(The |A |I |I'll |Is |He Who|You're|That Other|Seeking|Two Photos|Jessica|"
                    r"Detective|Agency|Knowhere|Go for|Whimsical|Climb|In Your)")


def _texto(valor) -> str:
    return str(valor or "").strip()


def clasificar(lugar: str) -> tuple[str | None, str | None]:
    """Devuelve (zona, método) de un lugar de yokaidex; cualquiera de los dos puede ser None."""
    s = lugar.strip().lower()
    primera = lugar.split(" - ")[0].strip()
    if "fusion" in s:
        return None, "Fusión"
    if "qr code" in s:
        return None, "Código QR"
    if s.startswith("evol"):
        return None, "Evolución"
    if "crank-a-kai" in s:
        # En YW1 la máquina está dentro del Monte Wildwood: «Mt.Wildwood - Crank-a-kai - Red Coin»
        zona = None if "crank-a-kai" in primera.lower() else ZONAS.get(primera, primera)
        return zona, "Crank-a-kai"
    if "medallium" in s:
        return None, "Medallium"
    if "story" in s:
        return None, "Historia"
    if s.startswith("trade"):
        return None, "Intercambio"
    if s.startswith("quest"):
        return None, "Misión"
    if s.startswith("link ("):
        return None, "Enlace con otro juego"
    if primera.lower() == "e-shop":
        return None, "Descarga (eShop)"
    if s.startswith("yo-kai ring"):
        return None, "Yo-kai Ring"
    if "yo-kai spot" in s:
        return None, "Punto Yo-kai"
    if s.startswith("raft"):
        return None, "Balsa"
    if MISION.search(primera):
        return None, "Misión"
    return ZONAS.get(primera, primera), None


def _stats(crudas: dict) -> dict | None:
    try:
        return {STATS[k]: int(str(crudas[k]).strip()) for k in STATS}
    except (KeyError, ValueError):
        return None  # los jefes no traen estadísticas


def _accion(crudo: dict, *, poder: bool = True, descripcion: bool = False) -> dict | None:
    if not crudo or not _texto(crudo.get("name")):
        return None
    d = {"nombre": _texto(crudo["name"])}
    if poder and _texto(crudo.get("power")):
        d["poder"] = _texto(crudo["power"])
    if descripcion and _texto(crudo.get("description")):
        d["descripcion"] = _texto(crudo["description"])
    return d


def yokai(crudo: dict, juego: str, posicion: int, imagenes: dict | None = None) -> dict:
    tribu_en = _texto(crudo.get("tribe")).lower()
    es_jefe = tribu_en == "boss"
    numero = _texto(crudo.get("yokaiNumber"))
    stats = _stats(crudo.get("stats") or {})
    zonas, metodos = set(), set()
    for lugar in crudo.get("locations") or []:
        zona, metodo = clasificar(lugar)
        if zona:
            zonas.add(zona)
        if metodo:
            metodos.add(metodo)
    rango = _texto(crudo.get("rank")).upper() or None
    return {
        # Los jefes no tienen número: se usa su posición en la lista
        "_id": f"{juego}-{numero}" if numero.isdigit() and not es_jefe else f"{juego}-J{posicion:03d}",
        "juego": juego,
        "juegoNombre": fuentes.JUEGOS[juego]["nombre"],
        "numero": int(numero) if numero.isdigit() else None,
        "nombre": _texto(crudo.get("name")),
        # yokaidex traía imágenes de Cloudinary que ya no existen: se usan las de la Yo-kai Watch Wiki
        "imagen": (imagenes or {}).get(_texto(crudo.get("name"))),
        "descripcion": _texto(crudo.get("description")) or None,
        "tribu": TRIBUS.get(tribu_en, tribu_en.capitalize() or None),
        "esJefe": es_jefe,
        "rango": rango if rango in {"E", "D", "C", "B", "A", "S"} else None,
        "elemento": ELEMENTOS.get(_texto(crudo.get("element")).lower()),
        "debilidad": ELEMENTOS.get(_texto(crudo.get("weakness")).lower()),
        "comida": COMIDAS.get(_texto(crudo.get("favouriteFood")).lower()),
        "stats": stats,
        "totalStats": sum(stats.values()) if stats else None,
        "habilidad": _accion(crudo.get("skill"), poder=False, descripcion=True),
        "ataque": _accion(crudo.get("attack")),
        "tecnica": _accion(crudo.get("technique")),
        "almaTotal": _accion(crudo.get("soultime"), descripcion=True),
        "lugares": [_texto(l) for l in crudo.get("locations") or [] if _texto(l)],
        "zonas": sorted(zonas),
        "metodos": sorted(metodos),
        "soloFusion": metodos == {"Fusión"} and not zonas,
    }


def transformar(crudos: dict[str, list[dict]], imagenes: dict | None = None) -> list[dict]:
    return [yokai(c, juego, i, imagenes) for juego, lista in crudos.items() for i, c in enumerate(lista, 1)]
