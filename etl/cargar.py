"""Carga: datos/yokai.json en MongoDB, reemplazando lo que hubiera, y crea los índices.

Uso:  python -m etl.cargar [--uri mongodb://127.0.0.1:27017] [--db yokai_bi]
"""
import argparse
import json
from pathlib import Path

from pymongo import ASCENDING, DESCENDING, MongoClient

DATOS = Path(__file__).resolve().parent.parent / "datos" / "yokai.json"
INDICES = [
    [("juego", ASCENDING), ("tribu", ASCENDING)],
    [("rango", ASCENDING)],
    [("elemento", ASCENDING)],
    [("comida", ASCENDING)],
    [("zonas", ASCENDING)],
    [("totalStats", DESCENDING)],
    [("nombre", ASCENDING)],
]


def cargar(docs: list[dict], uri: str, db: str) -> int:
    coleccion = MongoClient(uri, serverSelectionTimeoutMS=5000)[db]["yokai"]
    coleccion.drop()
    coleccion.insert_many(docs)
    for campos in INDICES:
        coleccion.create_index(campos)
    return coleccion.count_documents({})


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("--uri", default="mongodb://127.0.0.1:27017")
    p.add_argument("--db", default="yokai_bi")
    a = p.parse_args()
    total = cargar(json.loads(DATOS.read_text(encoding="utf-8")), a.uri, a.db)
    print(f"{a.db}.yokai: {total} documentos")
