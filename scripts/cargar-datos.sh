#!/usr/bin/env bash
# Carga datos/yokai.json (lo genera el ETL) en el MongoDB del contenedor, reemplazando lo anterior.
# El .json no está en GitHub: se copia al VPS con scp desde la PC donde se corrió el ETL.
# Uso (en el VPS):  cd /opt/yokai-bi && ./scripts/cargar-datos.sh
set -euo pipefail
cd "$(dirname "$0")/.."
set -a; source .env; set +a
URI="mongodb://${MONGO_USUARIO}:${MONGO_CLAVE}@localhost:27017/yokai_bi?authSource=admin"

echo "==> mongoimport: datos/yokai.json"
docker compose cp datos/yokai.json mongo:/tmp/yokai.json
docker compose exec -T mongo mongoimport --quiet --uri "$URI" --collection yokai --drop --jsonArray --file /tmp/yokai.json
docker compose exec -T mongo rm -f /tmp/yokai.json

echo "==> Índices y conteo"
docker compose exec -T mongo mongosh --quiet "$URI" --eval '
  db.yokai.createIndex({ juego: 1, tribu: 1 });
  db.yokai.createIndex({ rango: 1 });
  db.yokai.createIndex({ elemento: 1 });
  db.yokai.createIndex({ comida: 1 });
  db.yokai.createIndex({ zonas: 1 });
  db.yokai.createIndex({ totalStats: -1 });
  db.yokai.createIndex({ nombre: 1 });
  print("Yo-kai: " + db.yokai.countDocuments() +
        " · YW1: " + db.yokai.countDocuments({ juego: "YW1" }) +
        " · YW3: " + db.yokai.countDocuments({ juego: "YW3" }));
'
