# Yo-kai BI

Dashboard de inteligencia de negocios sobre los Yo-kai de **Yo-kai Watch 1** y **Yo-kai Watch 3** (997 en total), hecho con **MongoDB** y una arquitectura **cliente-servidor**.

En línea: **https://yokai.dbltech.tech**

Curso Inteligencia de Negocios, 2026. Grupo:
- Alonso Díaz Gutiérrez
- Eduardo Rivera López
- Frank López Carbajal
- Luis López Lapa

## Preguntas de negocio

1. ¿Qué tribu de Yo-kai es la más fuerte?
2. ¿Cómo se reparten los rangos (de la E a la S) y los elementos?
3. ¿Qué comida conviene llevar para hacerse amigo de más Yo-kai, y en qué zonas aparecen más?
4. ¿Qué cambió entre Yo-kai Watch 1 y Yo-kai Watch 3?

## Arquitectura cliente-servidor

```
 CLIENTE (web/)                    SERVIDOR (api/)                     BASE DE DATOS
 HTML + JavaScript  ── HTTP ──►    API REST en Spring Boot   ──────►   MongoDB 8
 fetch + Chart.js   ◄── JSON ──    Java 21                   ◄──────   colección «yokai»
```

- **Cliente** (`web/`): página HTML con JavaScript. No guarda datos; los pide a la API con `fetch` y los dibuja con Chart.js. Los filtros quedan en la URL, así que se puede compartir la vista exacta.
- **Servidor** (`api/`): Spring Boot organizado en `controller`, `service`, `repository`, `model` y `dto`.
  - `Yokai` está marcado con `@Document`.
  - `YokaiRepository` usa Spring Data: `countByJuego` arma la consulta solo con el nombre del método.
  - Los cálculos son aggregation pipelines (`Pipelines.java`), los mismos que se prueban en MongoDB Compass.
- **Base de datos**: MongoDB, con un documento por Yo-kai: tribu, rango, elemento, comida favorita, estadísticas, lugares y métodos para conseguirlo.

## Datos (ETL en Python, `etl/`)

1. **Extrae** de [yokaidex](https://github.com/mohan-murali/yokaidex) (licencia MIT), en un commit fijo. Los archivos `.js` se leen como texto con `json5`; no se ejecutan.
2. Busca la imagen de cada Yo-kai en la Yo-kai Watch Wiki.
3. **Transforma**:
   - traduce tribus, elementos y comidas al español;
   - separa los **lugares** del mapa de los **métodos** para conseguirlos (fusión, código QR, evolución, Crank-a-kai…).
4. **Controla** que los totales cuadren con la fuente (245 + 752 = 997). Si algo no cuadra, se detiene.
5. Guarda `datos/yokai.json`. Ese archivo no se sube a GitHub: se genera con el ETL.

Yo-kai Watch, sus imágenes y sus textos son © Level-5. Se usan solo con fines académicos.

## Correr en local

Requisitos: MongoDB en `127.0.0.1:27017`, Java 21, Python 3.11 o superior.

```bash
# 1. Datos: genera datos/yokai.json y lo carga en la base yokai_bi
pip install -r etl/requirements.txt
python -m etl.correr --cargar

# 2. Servidor (puerto 8080)
cd api && ./mvnw spring-boot:run

# 3. Cliente (puerto 8081), en otra terminal
cd web && python -m http.server 8081
```

Abrir http://localhost:8081

**Pruebas:**
- `python -m pytest etl/tests`
- `cd api && ./mvnw test`: compara cada pipeline con el mismo cálculo hecho en Java y verifica los números reales.

## Endpoints

Todos aceptan los filtros por la URL, por ejemplo `?juegos=YW1&tribus=Valiente,Robusta&rangos=S&elementos=Fuego&comidas=Carne`.

| Endpoint | Qué devuelve |
|---|---|
| `/api/resumen` | Totales: Yo-kai, rango S, tribus, zonas, solo por fusión |
| `/api/destacados` | Lo que más sobresale, con el filtro que lo aísla |
| `/api/tribus` | Promedio de estadísticas por tribu y juego |
| `/api/rangos`, `/api/elementos`, `/api/comidas` | Conteos para los gráficos |
| `/api/zonas`, `/api/metodos` | Dónde aparecen y cómo se consiguen |
| `/api/top?n=5` | Los más fuertes de cada juego |
| `/api/comparativo` | Yo-kai Watch 1 contra Yo-kai Watch 3 |
| `/api/hallazgos` | Respuestas a las cuatro preguntas |
| `/api/yokai?q=&pagina=` | Lista de Yo-kai con búsqueda |
| `/api/opciones` | Valores de cada filtro |
| `/api/salud` | Versión de MongoDB y conteo por juego |

## Despliegue (VPS con Docker)

`docker-compose.yml` levanta tres contenedores:
- `mongo`: la base de datos;
- `api`: el servidor;
- `web`: nginx con el cliente, que reenvía `/api` al servidor.

El dominio y el certificado SSL los pone Caddy (`caddy/yokai-bi.caddy`). MongoDB solo escucha dentro del VPS; Compass entra por un túnel SSH.

```bash
git clone https://github.com/DBLTECH2026/yokai-bi.git /opt/yokai-bi && cd /opt/yokai-bi
cp .env.ejemplo .env        # y cambiar la clave
docker compose up -d --build
scp datos/yokai.json …      # desde la PC donde se corrió el ETL
./scripts/cargar-datos.sh   # mongoimport + índices
```
