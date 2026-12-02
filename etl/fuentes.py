"""De dónde salen los datos: yokaidex (https://github.com/mohan-murali/yokaidex, licencia MIT).

Se fija un commit para que el ETL siempre lea exactamente lo mismo.
Las imágenes y los textos de los Yo-kai son © Level-5: se usan solo con fines académicos.
"""
REPO = "mohan-murali/yokaidex"
COMMIT = "73e2a97d22cbfc05782ce3096c19891b957b791d"
LICENCIA = "MIT"

JUEGOS = {
    "YW1": {"nombre": "Yo-kai Watch 1", "archivo": "src/mocks/yokai-watch-1/yokais.js"},
    "YW3": {"nombre": "Yo-kai Watch 3", "archivo": "src/mocks/yokai-watch-3/yokais.js"},
}


def url(juego: str) -> str:
    return f"https://raw.githubusercontent.com/{REPO}/{COMMIT}/{JUEGOS[juego]['archivo']}"
