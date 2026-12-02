package pe.yokaibi;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import org.bson.BsonArray;
import org.bson.BsonDocument;
import org.bson.BsonValue;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;

/**
 * Carga un JSON de Yo-kai en una base de prueba del MongoDB local (127.0.0.1:27017) antes de las pruebas.
 * Las bases de prueba nunca son yokai_bi: se pueden borrar sin perder nada.
 */
public abstract class BaseMongoTest {
    private static final Map<String, List<BsonDocument>> CARGADOS = new ConcurrentHashMap<>();

    @Autowired
    protected MongoTemplate mongo;

    /** Ruta del JSON desde la carpeta api/. */
    protected abstract Path datos();

    protected List<BsonDocument> docs() {
        return CARGADOS.get(mongo.getDb().getName());
    }

    @BeforeEach
    void cargar() throws IOException {
        String base = mongo.getDb().getName();
        if (CARGADOS.containsKey(base)) {
            return;
        }
        List<BsonDocument> docs = BsonArray.parse(Files.readString(datos())).stream().map(BsonValue::asDocument)
                .toList();
        var c = mongo.getCollection("yokai").withDocumentClass(BsonDocument.class);
        c.drop();
        c.insertMany(docs);
        CARGADOS.put(base, docs);
    }

    /** Conteo hecho en Java, sin MongoDB: sirve para comprobar lo que calcula el pipeline. */
    protected long contar(Predicate<BsonDocument> condicion) {
        return docs().stream().filter(condicion).count();
    }

    protected static Predicate<BsonDocument> juego(String juego) {
        return d -> d.getString("juego").getValue().equals(juego);
    }

    protected static Predicate<BsonDocument> sinJefes() {
        return d -> !d.getBoolean("esJefe").getValue();
    }

    protected static String texto(BsonDocument d, String campo) {
        BsonValue v = d.get(campo);
        return v == null || v.isNull() ? null : v.asString().getValue();
    }
}
