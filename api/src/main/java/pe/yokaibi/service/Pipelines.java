package pe.yokaibi.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bson.Document;

/**
 * Aggregation pipelines escritos igual que en la pestaña «Aggregations» de MongoDB Compass.
 * "__FILTRO__" se reemplaza por el $match de los filtros DESPUÉS de parsear el JSON:
 * así un valor que llega por la URL nunca puede inyectar operadores.
 */
public final class Pipelines {
    private Pipelines() {
    }

    /** Parsea un arreglo JSON de etapas y reemplaza los marcadores por sus valores. */
    public static List<Document> de(String json, Map<String, Object> valores) {
        List<Document> etapas = Document.parse("{p:" + json + "}").getList("p", Document.class);
        List<Document> salida = new ArrayList<>();
        for (Document etapa : etapas) {
            salida.add((Document) reemplazar(etapa, valores));
        }
        return salida;
    }

    private static Object reemplazar(Object nodo, Map<String, Object> valores) {
        if (nodo instanceof String s && valores.containsKey(s)) {
            return valores.get(s);
        }
        if (nodo instanceof Document d) {
            Document copia = new Document();
            d.forEach((k, v) -> copia.append(k, reemplazar(v, valores)));
            return copia;
        }
        if (nodo instanceof List<?> lista) {
            return lista.stream().map(v -> reemplazar(v, valores)).toList();
        }
        return nodo;
    }

    public static final String RESUMEN = """
            [
              { $match: "__FILTRO__" },
              { $facet: {
                  totales: [
                    { $group: {
                        _id: null,
                        yokai:      { $sum: 1 },
                        jefes:      { $sum: { $cond: [ "$esJefe", 1, 0 ] } },
                        rangoS:     { $sum: { $cond: [ { $eq: [ "$rango", "S" ] }, 1, 0 ] } },
                        soloFusion: { $sum: { $cond: [ "$soloFusion", 1, 0 ] } },
                        tribus:     { $addToSet: "$tribu" }
                    } },
                    { $project: { _id: 0, yokai: 1, jefes: 1, rangoS: 1, soloFusion: 1, tribus: { $size: "$tribus" } } }
                  ],
                  porJuego: [ { $group: { _id: "$juego", yokai: { $sum: 1 } } }, { $sort: { _id: 1 } } ],
                  zonas:    [ { $unwind: "$zonas" }, { $group: { _id: "$zonas" } }, { $count: "zonas" } ]
              } }
            ]""";

    /** El mismo que se prueba en Compass: agrupa por tribu y calcula el promedio de estadísticas. */
    public static final String TRIBUS = """
            [
              { $match: "__FILTRO__" },
              { $match: { esJefe: false } },
              { $group: {
                  _id: { juego: "$juego", tribu: "$tribu" },
                  yokai:    { $sum: 1 },
                  promedio: { $avg: "$totalStats" },
                  maximo:   { $max: "$totalStats" }
              } },
              { $sort: { "_id.juego": 1, promedio: -1 } }
            ]""";

    public static final String RANGOS = """
            [
              { $match: "__FILTRO__" },
              { $match: { rango: { $ne: null } } },
              { $group: { _id: { juego: "$juego", rango: "$rango" }, yokai: { $sum: 1 } } },
              { $sort: { "_id.juego": 1, "_id.rango": 1 } }
            ]""";

    /** Los 5 más fuertes de cada juego ($topN ordena dentro de cada grupo). */
    public static final String TOP = """
            [
              { $match: "__FILTRO__" },
              { $match: { esJefe: false } },
              { $group: {
                  _id: "$juego",
                  yokai: { $topN: { n: "__N__", sortBy: { totalStats: -1, nombre: 1 }, output: "$$ROOT" } }
              } },
              { $sort: { _id: 1 } }
            ]""";

    public static final String PROMEDIO = """
            [
              { $match: "__FILTRO__" },
              { $match: { esJefe: false } },
              { $group: { _id: null, promedio: { $avg: "$totalStats" } } }
            ]""";

    private static final Set<String> CAMPOS = Set.of("elemento", "comida", "tribu", "rango");
    private static final Set<String> LISTAS = Set.of("zonas", "metodos");

    /** Cuántos Yo-kai hay por cada valor de un campo (elemento, comida…). El campo lo pone el código, no la URL. */
    public static String porCampo(String campo) {
        if (!CAMPOS.contains(campo)) {
            throw new IllegalArgumentException(campo);
        }
        return """
                [
                  { $match: "__FILTRO__" },
                  { $match: { %1$s: { $ne: null } } },
                  { $group: { _id: "$%1$s", yokai: { $sum: 1 } } },
                  { $sort: { yokai: -1, _id: 1 } }
                ]""".formatted(campo);
    }

    /** Lo mismo para un arreglo (zonas, métodos): $unwind abre el arreglo en un documento por valor. */
    public static String porLista(String campo) {
        if (!LISTAS.contains(campo)) {
            throw new IllegalArgumentException(campo);
        }
        return """
                [
                  { $match: "__FILTRO__" },
                  { $unwind: "$%1$s" },
                  { $group: { _id: "$%1$s", yokai: { $sum: 1 } } },
                  { $sort: { yokai: -1, _id: 1 } }
                ]""".formatted(campo);
    }
}
