"""Guion del video de Yo-kai BI (trabajo en grupo): una sola fuente para el guion general,
el guion de cada integrante (Word y PDF) y guion.json para el montaje.

Uso:  python video/guion.py "<carpeta de salida>"
"""
import json
import sys
from pathlib import Path

INTEGRANTES = {
    "luis": "Luis López Lapa",
    "alonso": "Alonso Díaz Gutiérrez",
    "eduardo": "Eduardo Rivera López",
    "frank": "Frank López Carbajal",
}

ESCENAS = [
    {"id": 1, "quien": "luis", "titulo": "Presentación",
     "pantalla": "El dashboard en https://yokai.dbltech.tech, con un recorrido rápido.",
     "leer": "Hola, somos el grupo de Inteligencia de Negocios: Alonso Díaz Gutiérrez, Eduardo Rivera López, "
             "Frank López Carbajal y yo, Luis López Lapa. Les presentamos Yo-kai BI, un proyecto de inteligencia "
             "de negocios con MongoDB y una arquitectura cliente-servidor. Tomamos los datos de los videojuegos "
             "Yo-kai Watch 1 y Yo-kai Watch 3, 997 Yo-kai en total, y los convertimos en un dashboard publicado en "
             "internet que responde preguntas con datos. Cada uno de nosotros les va a explicar una parte."},
    {"id": 2, "quien": "alonso", "titulo": "Las preguntas de negocio",
     "pantalla": "Lámina con las cuatro preguntas.",
     "leer": "Gracias, Luis. Soy Alonso Díaz y les cuento qué queríamos responder. Primera: ¿qué tribu de Yo-kai "
             "es la más fuerte? Segunda: ¿cómo se reparten los rangos, de la E a la S, y los elementos? Tercera: "
             "¿qué comida conviene llevar para hacerse amigo de más Yo-kai, y en qué zonas aparecen más? Y cuarta: "
             "¿qué cambió entre Yo-kai Watch 1 y Yo-kai Watch 3? Son las mismas preguntas que se haría una empresa "
             "con sus productos: qué rinde más, qué se repite y dónde conviene invertir."},
    {"id": 3, "quien": "alonso", "titulo": "Arquitectura cliente-servidor",
     "pantalla": "Diagrama: cliente (HTML + JavaScript) → servidor (API Spring Boot) → MongoDB.",
     "leer": "El proyecto usa una arquitectura cliente-servidor, la misma del ejemplo de la PokeAPI que vimos en "
             "clase. El cliente es una página web en HTML y JavaScript: no guarda datos, solo los pide y los "
             "dibuja. El servidor es una API en Spring Boot con Java 21: recibe cada pedido, consulta la base de "
             "datos y responde en formato JSON. Y la base de datos es MongoDB, que guarda cada Yo-kai como un "
             "documento. El cliente y el servidor se comunican por HTTP y son independientes: podríamos cambiar el "
             "diseño de la página sin tocar el servidor."},
    {"id": 4, "quien": "alonso", "titulo": "Los datos y el ETL",
     "pantalla": "Lámina del ETL (yokaidex → Python → MongoDB) y la terminal con el control de 997 Yo-kai.",
     "leer": "Los datos vienen de yokaidex, un proyecto público en GitHub con licencia MIT, que tiene los 245 "
             "Yo-kai de Yo-kai Watch 1 y los 752 de Yo-kai Watch 3. Un script en Python, el ETL, los descarga, "
             "traduce las tribus y los elementos al español, separa los lugares de los métodos para conseguirlos, "
             "como la fusión o los códigos QR, y los carga en MongoDB. Además verifica que el total cuadre: 997 "
             "Yo-kai. Las imágenes son de Level-5 y las usamos solo con fines académicos, con su crédito."},
    {"id": 5, "quien": "eduardo", "titulo": "MongoDB y Compass",
     "pantalla": "MongoDB Compass: base yokai_bi, colección yokai, un documento abierto, un filtro y un pipeline.",
     "leer": "Hola, soy Eduardo Rivera. Este es MongoDB Compass conectado a nuestra base yokai_bi. Aquí está la "
             "colección yokai, con un documento por cada Yo-kai: su número, tribu, rango, elemento, comida "
             "favorita, sus estadísticas y la lista de lugares, todo junto en un mismo documento. Puedo filtrar, "
             "por ejemplo, solo los de rango S de Yo-kai Watch 3. Y en la pestaña de agregaciones pego un pipeline "
             "que agrupa por tribu y calcula el promedio de estadísticas. Ese mismo pipeline es el que usa nuestro "
             "servidor."},
    {"id": 6, "quien": "eduardo", "titulo": "El servidor en Spring Boot",
     "pantalla": "Código: Yokai.java con @Document, YokaiRepository, los pipelines y el controller. Luego las pruebas.",
     "leer": "Ahora el servidor. En el paquete model está la clase Yokai, marcada con arroba Document para que "
             "Spring la guarde en MongoDB. En repository usamos Spring Data: con solo escribir el nombre del "
             "método, como count by juego, Spring arma la consulta. En service están los pipelines de agregación, "
             "y en controller los endpoints con GetMapping. Todos reciben los filtros por la URL: juego, tribu, "
             "rango, elemento y comida. Y antes de publicar, las pruebas automáticas confirman que los números "
             "cuadran."},
    {"id": 7, "quien": "eduardo", "titulo": "El cliente web",
     "pantalla": "Código de app.js (fetch a la API) y el dashboard funcionando en local.",
     "leer": "El cliente es independiente del servidor, igual que en el ejemplo del curso: el HTML corre en un "
             "puerto y la API en otro. El archivo app.js hace las llamadas con fetch, recibe el JSON y dibuja los "
             "gráficos con Chart.js. Al tocar una barra o un destacado, se aplica un filtro y la página vuelve a "
             "pedirle los datos al servidor. Los filtros quedan en la dirección, así que se puede compartir "
             "exactamente la vista que se está mirando."},
    {"id": 8, "quien": "frank", "titulo": "GitHub",
     "pantalla": "El repositorio público DBLTECH2026/yokai-bi y su README.",
     "leer": "Hola, soy Frank López. Todo el código está en un repositorio público en GitHub llamado yokai-bi. "
             "Tiene un README que explica cómo correrlo y cómo desplegarlo, y separa claramente las partes: el "
             "cliente en la carpeta web, el servidor en la carpeta api y el ETL en Python. Así cualquiera puede "
             "clonarlo y levantar el proyecto completo."},
    {"id": 9, "quien": "luis", "titulo": "Configurar el DNS",
     "pantalla": "hPanel de Hostinger → dbltech.tech → DNS: registros A y AAAA de «yokai». Luego nslookup.",
     "leer": "Ahora les muestro cómo lo publicamos. Primero el dominio: en el panel de Hostinger, en la zona DNS "
             "de dbltech.tech, creo un registro A con el nombre yokai que apunta a la IP del servidor, y un "
             "registro AAAA con su dirección IPv6. Con nslookup comprobamos que yokai.dbltech.tech ya responde con "
             "la IP correcta."},
    {"id": 10, "quien": "luis", "titulo": "Despliegue en el VPS",
     "pantalla": "Terminal por SSH: git clone, .env, docker compose up -d --build y docker compose ps.",
     "leer": "Después entro al servidor por SSH. Es un VPS con Ubuntu y Docker. Clono el repositorio, creo el "
             "archivo de variables con la clave de la base de datos y levanto todo con un solo comando: docker "
             "compose up. Docker construye la imagen de la API con Maven y deja corriendo tres contenedores: la "
             "base de datos, el servidor y el cliente."},
    {"id": 11, "quien": "luis", "titulo": "Carga de datos",
     "pantalla": "Terminal: copia de los JSON y el script de carga con mongoimport (997 Yo-kai).",
     "leer": "La base del servidor empieza vacía, así que copio los archivos JSON que generó el ETL y corro el "
             "script de carga, que usa mongoimport dentro del contenedor y crea los índices. Al final cuenta los "
             "documentos: 997 Yo-kai, 245 de Yo-kai Watch 1 y 752 de Yo-kai Watch 3."},
    {"id": 12, "quien": "luis", "titulo": "Cada contenedor",
     "pantalla": "Terminal: mongosh, el endpoint de salud, nginx y el bloque de Caddy.",
     "leer": "Veamos cada contenedor. El primero es mongo: entro con mongosh y cuento los documentos. El segundo "
             "es la API de Spring Boot: su endpoint de salud responde con la versión de MongoDB. El tercero es "
             "web, un nginx que entrega el HTML y reenvía todo lo que empieza con barra api al servidor de Spring "
             "Boot. Por último, el proxy Caddy recibe el dominio y pone el certificado SSL, el candado de "
             "seguridad."},
    {"id": 13, "quien": "frank", "titulo": "Compass por túnel SSH",
     "pantalla": "Compass: conexión con Proxy/SSH al VPS y la misma colección en producción.",
     "leer": "Un detalle de seguridad: MongoDB no está abierto a internet. Entonces, ¿cómo lo vemos desde Compass? "
             "Con un túnel SSH. En la conexión elijo la opción SSH con llave, pongo el servidor y la llave, y "
             "Compass entra por ese túnel. Aquí están los mismos 997 Yo-kai, pero ahora en el servidor de "
             "producción."},
    {"id": 14, "quien": "frank", "titulo": "El dashboard y los hallazgos",
     "pantalla": "https://yokai.dbltech.tech: filtros, destacados, tribus, comida, zonas, YW1 contra YW3 y hallazgos.",
     "leer": "Y este es el resultado en internet, en yokai.dbltech.tech. Arriba están los filtros: juego, tribu, "
             "rango, elemento y comida, y se pueden combinar. En Yo-kai Watch 1, las tribus Valiente y Robusta "
             "empatan como las más fuertes, y la Misteriosa es la más débil. El Yo-kai más fuerte es Gilgaros, de "
             "rango S. La comida que más Yo-kai aceptan son las verduras y los mariscos, y el Monte Wildwood es la "
             "zona donde más aparecen. En Yo-kai Watch 3, los de rango S pasan de 42 a 163, la comida favorita "
             "cambia a la carne, y 79 Yo-kai solo se consiguen por fusión."},
    {"id": 15, "quien": "frank", "titulo": "Cierre",
     "pantalla": "Lámina final: conclusiones, integrantes y enlaces.",
     "leer": "En resumen: con una arquitectura cliente-servidor, MongoDB guarda los datos como documentos, Spring "
             "Boot los convierte en indicadores y el cliente web los muestra con filtros a quien tiene que "
             "decidir. Aunque los datos son de un videojuego, el método es el mismo que usaría una empresa con sus "
             "clientes y sus productos. Gracias por su atención."},
]

PALABRAS_POR_SEGUNDO = 2.4


def duracion(texto: str) -> int:
    return round(len(texto.split()) / PALABRAS_POR_SEGUNDO)


def mmss(seg: int) -> str:
    return f"{seg // 60} min {seg % 60:02d} s"


def instrucciones(nombre_corto: str) -> list[str]:
    return [
        "Graba UN AUDIO POR ESCENA y ponle de nombre el número de la escena (por ejemplo «05.mp3»). "
        "Sirven notas de voz de WhatsApp, mp3, m4a o wav.",
        "Si prefieres, graba un solo audio con todas tus escenas en orden, dejando 2 segundos de silencio entre una y otra.",
        "Lugar en silencio, el celular a un palmo de la boca y sin música de fondo.",
        "Deja 1 segundo de silencio al empezar y al terminar. Si te equivocas, repite la escena completa.",
        "Lee tranquilo y natural; puedes decirlo con tus palabras, pero respeta los números.",
        "Envía tus audios por WhatsApp a Luis López Lapa.",
    ]


def doc_nuevo():
    from docx import Document
    from docx.oxml import OxmlElement
    from docx.oxml.ns import qn
    from docx.shared import Pt
    doc = Document()
    for lang in doc.styles.element.iter(qn("w:lang")):
        for atributo in ("w:val", "w:eastAsia"):
            if lang.get(qn(atributo)) is not None:
                lang.set(qn(atributo), "es-PE")
    normal = doc.styles["Normal"]
    normal.font.name = "Calibri"
    normal.font.size = Pt(13)
    rpr = normal.element.get_or_add_rPr()
    lang = OxmlElement("w:lang")
    lang.set(qn("w:val"), "es-PE")
    rpr.append(lang)
    return doc


def agregar_escena(doc, e, con_nombre=True):
    from docx.shared import Pt, RGBColor
    quien = f" — {INTEGRANTES[e['quien']]}" if con_nombre else ""
    doc.add_heading(f"Escena {e['id']:02d} · {e['titulo']}{quien}  (~{duracion(e['leer'])} s)", level=1)
    p = doc.add_paragraph()
    r = p.add_run("En pantalla: " + e["pantalla"])
    r.italic = True
    r.font.size = Pt(10)
    r.font.color.rgb = RGBColor(0x5A, 0x5A, 0x60)
    doc.add_paragraph(e["leer"])


def escribir_docx(carpeta: Path):
    total = sum(duracion(e["leer"]) for e in ESCENAS)
    # Guion general
    doc = doc_nuevo()
    doc.add_heading("Guion del video · Yo-kai BI", level=0)
    doc.add_paragraph("Grupo: " + ", ".join(INTEGRANTES.values()) + f". Duración estimada de las voces: {mmss(total)}.")
    tabla = doc.add_table(rows=1, cols=3)
    tabla.style = "Light Grid Accent 1"
    for c, t in zip(tabla.rows[0].cells, ("Integrante", "Escenas", "Tiempo aprox.")):
        c.text = t
    for clave, nombre in INTEGRANTES.items():
        mias = [e for e in ESCENAS if e["quien"] == clave]
        fila = tabla.add_row().cells
        fila[0].text = nombre
        fila[1].text = ", ".join(f"{e['id']:02d}" for e in mias)
        fila[2].text = mmss(sum(duracion(e["leer"]) for e in mias))
    for e in ESCENAS:
        agregar_escena(doc, e)
    doc.save(carpeta / "GUION GENERAL - Yokai BI.docx")
    # Un guion por integrante
    for clave, nombre in INTEGRANTES.items():
        mias = [e for e in ESCENAS if e["quien"] == clave]
        doc = doc_nuevo()
        doc.add_heading(f"Guion de {nombre}", level=0)
        doc.add_paragraph(f"Video «Yo-kai BI» · Inteligencia de Negocios. Te tocan las escenas "
                          f"{', '.join(f'{e['id']:02d}' for e in mias)} (unos {mmss(sum(duracion(e['leer']) for e in mias))} de voz).")
        doc.add_heading("Cómo grabar", level=2)
        for linea in instrucciones(clave):
            doc.add_paragraph(linea, style="List Bullet")
        for e in mias:
            agregar_escena(doc, e, con_nombre=False)
        doc.save(carpeta / f"GUION - {nombre}.docx")


if __name__ == "__main__":
    aqui = Path(__file__).resolve().parent
    (aqui / "guion.json").write_text(json.dumps({"integrantes": INTEGRANTES, "escenas": ESCENAS},
                                                ensure_ascii=False, indent=1), encoding="utf-8")
    if len(sys.argv) > 1:
        destino = Path(sys.argv[1])
        destino.mkdir(parents=True, exist_ok=True)
        escribir_docx(destino)
    for clave, nombre in INTEGRANTES.items():
        mias = [e for e in ESCENAS if e["quien"] == clave]
        print(f"{nombre}: escenas {', '.join(str(e['id']) for e in mias)} · ~{mmss(sum(duracion(e['leer']) for e in mias))}")
    print(f"Total voz ~{mmss(sum(duracion(e['leer']) for e in ESCENAS))}")
