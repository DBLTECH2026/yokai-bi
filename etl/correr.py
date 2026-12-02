"""ETL completo de Yo-kai BI: extrae de yokaidex, transforma, controla y guarda datos/yokai.json.

Uso:  python -m etl.correr            (solo genera datos/yokai.json)
      python -m etl.correr --cargar   (además lo carga en el MongoDB local, base yokai_bi)
"""
import argparse
import json
from collections import Counter

from etl import fuentes
from etl.cargar import DATOS, cargar
from etl.extraer import extraer
from etl.guardas import controlar
from etl.imagenes import buscar
from etl.transformar import transformar


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--cargar", action="store_true")
    p.add_argument("--uri", default="mongodb://127.0.0.1:27017")
    p.add_argument("--db", default="yokai_bi")
    a = p.parse_args()

    print(f"==> 1. Extraer: github.com/{fuentes.REPO} @ {fuentes.COMMIT[:7]} (licencia {fuentes.LICENCIA})")
    crudos = extraer()
    for juego, lista in crudos.items():
        print(f"    {fuentes.JUEGOS[juego]['nombre']}: {len(lista)} Yo-kai")

    nombres = [str(c.get("name") or "").strip() for lista in crudos.values() for c in lista]
    imagenes = buscar(nombres)
    con_imagen = sum(1 for n in nombres if imagenes.get(n))
    print(f"    Imágenes (Yo-kai Watch Wiki, © Level-5): {con_imagen} de {len(nombres)}")

    print("==> 2. Transformar: tribus, elementos y comidas al español; lugares separados de los métodos")
    docs = transformar(crudos, imagenes)
    zonas = {z for d in docs for z in d["zonas"]}
    metodos = Counter(m for d in docs for m in d["metodos"])
    print(f"    {len(zonas)} zonas · métodos: " + ", ".join(f"{m} {n}" for m, n in metodos.most_common(5)))

    print("==> 3. Control contra la fuente")
    conteo = controlar(crudos, docs)
    for juego, n in conteo.items():
        print(f"    {juego}: {n} = {len(crudos[juego])}  OK")
    print(f"    TOTAL: {len(docs)} Yo-kai  OK")

    DATOS.parent.mkdir(exist_ok=True)
    DATOS.write_text(json.dumps(docs, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"==> 4. Guardado: datos/{DATOS.name} ({DATOS.stat().st_size // 1024} KB)")

    if a.cargar:
        total = cargar(docs, a.uri, a.db)
        estado = "OK" if total == len(docs) else "NO CUADRA"
        print(f"==> 5. MongoDB: {a.db}.yokai = {total} documentos  {estado}")


if __name__ == "__main__":
    main()
