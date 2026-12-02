"""Guardas del ETL: si algo no cuadra, el ETL se detiene y no se carga nada."""
from collections import Counter

RANGOS = {"E", "D", "C", "B", "A", "S"}


class ErrorDeControl(Exception):
    pass


def controlar(crudos: dict[str, list[dict]], docs: list[dict]) -> dict[str, int]:
    """Compara los documentos limpios con la fuente y devuelve el conteo por juego."""
    por_juego = Counter(d["juego"] for d in docs)
    for juego, lista in crudos.items():
        if por_juego[juego] != len(lista):
            raise ErrorDeControl(f"{juego}: la fuente tiene {len(lista)} y el ETL dejó {por_juego[juego]}")
    if len(docs) != sum(len(lista) for lista in crudos.values()):
        raise ErrorDeControl("el total no cuadra con la fuente")

    repetidos = [i for i, n in Counter(d["_id"] for d in docs).items() if n > 1]
    if repetidos:
        raise ErrorDeControl(f"_id repetidos: {repetidos[:5]}")

    for d in docs:
        if not d["nombre"] or not d["tribu"]:
            raise ErrorDeControl(f"{d['_id']}: falta nombre o tribu")
        if d["esJefe"]:
            continue
        if d["rango"] not in RANGOS:
            raise ErrorDeControl(f"{d['_id']} {d['nombre']}: rango inválido {d['rango']!r}")
        if not d["stats"] or d["totalStats"] <= 0:
            raise ErrorDeControl(f"{d['_id']} {d['nombre']}: sin estadísticas")
        if not d["comida"]:
            raise ErrorDeControl(f"{d['_id']} {d['nombre']}: comida sin traducir")
    return dict(sorted(por_juego.items()))
