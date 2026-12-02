import pytest

from etl.extraer import leer_js
from etl.guardas import ErrorDeControl, controlar
from etl.transformar import clasificar, transformar, yokai

PANDLE = {
    "name": "Pandle", "yokaiNumber": "001", "image": "https://ejemplo/pandle.png",
    "locations": ["Blossom Heights - Secret Byway", "Mt.Wildwood - Crank-a-kai - Red Coin ", "Fusion."],
    "skill": {"name": "Careless", "description": "Prone to be dealt critical attacks."},
    "attack": {"name": "Pesky Poke", "power": "15 to 67"}, "technique": {}, "soultime": {}, "inspirit": {},
    "stats": {"hp": "29", "str": "27", "spr": "19", "def": "17", "spd": "26"},
    "tribe": "brave", "element": "fire", "weakness": "water", "rank": "e", "favouriteFood": "rice balls",
}
JEFE = {"name": "Big Boss", "yokaiNumber": "", "locations": [], "stats": {}, "tribe": "boss",
        "element": "", "weakness": "", "rank": "", "favouriteFood": ""}


def test_lee_el_js_como_texto_sin_ejecutarlo():
    texto = "const yokais = [\n { name: 'Pandle', rank: 'e', },\n];\n\nexport default yokais;\n"
    assert leer_js(texto) == [{"name": "Pandle", "rank": "e"}]


@pytest.mark.parametrize("lugar, esperado", [
    ("Fusion.", (None, "Fusión")),
    ("QR Code", (None, "Código QR")),
    ("Evolve Pandle at Level 18.", (None, "Evolución")),
    ("Mt.Wildwood - Crank-a-kai - Red Coin ", ("Monte Wildwood", "Crank-a-kai")),
    ("Crank-a-Kai (BBQ)", (None, "Crank-a-kai")),
    ("The Shadowy Hero! Shurikenny!", (None, "Misión")),
    ("Downtown Springdale - Alleys", ("Downtown Springdale", None)),
    ("Mt. Wildwood - Shrine", ("Monte Wildwood", None)),
])
def test_separa_lugares_de_metodos(lugar, esperado):
    assert clasificar(lugar) == esperado


def test_documento_limpio_en_espanol():
    d = yokai(PANDLE, "YW1", 1)
    assert d["_id"] == "YW1-001"
    assert (d["tribu"], d["rango"], d["elemento"], d["comida"]) == ("Valiente", "E", "Fuego", "Onigiris")
    assert d["stats"] == {"pv": 29, "fue": 27, "esp": 19, "def": 17, "vel": 26}
    assert d["totalStats"] == 118
    assert d["zonas"] == ["Blossom Heights", "Monte Wildwood"]
    assert d["metodos"] == ["Crank-a-kai", "Fusión"]
    assert d["soloFusion"] is False


def test_solo_fusion():
    d = yokai({**PANDLE, "locations": ["Fusion."]}, "YW3", 5)
    assert d["soloFusion"] is True and d["zonas"] == []


def test_jefe_sin_numero_ni_estadisticas():
    d = yokai(JEFE, "YW1", 240)
    assert d["_id"] == "YW1-J240" and d["esJefe"] and d["tribu"] == "Jefe"
    assert d["rango"] is None and d["stats"] is None and d["totalStats"] is None


def test_control_cuadra_con_la_fuente():
    crudos = {"YW1": [PANDLE, JEFE], "YW3": [{**PANDLE, "yokaiNumber": "002"}]}
    assert controlar(crudos, transformar(crudos)) == {"YW1": 2, "YW3": 1}


def test_control_detiene_si_falta_uno():
    crudos = {"YW1": [PANDLE, JEFE]}
    with pytest.raises(ErrorDeControl):
        controlar(crudos, transformar(crudos)[:1])


def test_control_detiene_comida_sin_traducir():
    crudos = {"YW1": [{**PANDLE, "favouriteFood": "galletas raras"}]}
    with pytest.raises(ErrorDeControl):
        controlar(crudos, transformar(crudos))
