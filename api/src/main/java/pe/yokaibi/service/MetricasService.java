package pe.yokaibi.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.regex.Pattern;

import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;
import pe.yokaibi.dto.Dtos.Conteo;
import pe.yokaibi.dto.Dtos.Opcion;
import pe.yokaibi.dto.Dtos.Opciones;
import pe.yokaibi.dto.Dtos.Pagina;
import pe.yokaibi.dto.Dtos.Rango;
import pe.yokaibi.dto.Dtos.Resumen;
import pe.yokaibi.dto.Dtos.Salud;
import pe.yokaibi.dto.Dtos.Top;
import pe.yokaibi.dto.Dtos.Tribu;
import pe.yokaibi.dto.Dtos.YokaiCorto;
import pe.yokaibi.dto.Filtro;
import pe.yokaibi.dto.Juegos;
import pe.yokaibi.repository.YokaiRepository;

/** Indicadores según los filtros. Los cálculos los hace MongoDB; aquí solo se arma la respuesta. */
@Service
@RequiredArgsConstructor
public class MetricasService {
    static final String COLECCION = "yokai";
    static final Locale ES = Locale.forLanguageTag("es");
    private static final int POR_PAGINA = 24;

    private final MongoTemplate mongo;
    private final YokaiRepository repo;

    List<Document> agregar(String pipeline, Filtro f) {
        return agregar(pipeline, Map.of("__FILTRO__", Filtros.match(f)));
    }

    List<Document> agregar(String pipeline, Map<String, Object> valores) {
        return mongo.getCollection(COLECCION).aggregate(Pipelines.de(pipeline, valores)).into(new ArrayList<>());
    }

    static long n(Document d, String campo) {
        return d.get(campo) instanceof Number num ? num.longValue() : 0;
    }

    static double redondear(double valor) {
        return Math.round(valor * 10) / 10.0;
    }

    /** 148.8 → «148,8» (decimal con coma). */
    static String num(double valor) {
        return valor == Math.rint(valor) ? String.valueOf((long) valor)
                : String.format(ES, "%.1f", valor);
    }

    /** «A», «A y B», «A, B y C». */
    static String unir(List<String> nombres) {
        if (nombres.size() <= 1) {
            return String.join("", nombres);
        }
        return String.join(", ", nombres.subList(0, nombres.size() - 1)) + " y " + nombres.get(nombres.size() - 1);
    }

    /** Los que empatan en el primer lugar (comparando el valor ya redondeado a un decimal). */
    static <T> List<T> empatados(List<T> lista, ToDoubleFunction<T> valor) {
        if (lista.isEmpty()) {
            return List.of();
        }
        double mejor = lista.stream().mapToDouble(valor).map(MetricasService::redondear).max().orElseThrow();
        return lista.stream().filter(x -> redondear(valor.applyAsDouble(x)) == mejor).toList();
    }

    public Opciones opciones() {
        Filtro todo = Filtro.todo();
        List<Opcion> juegos = conteo("juego", todo).stream()
                .map(c -> new Opcion(c.nombre(), Juegos.nombre(c.nombre()), c.yokai())).toList();
        List<Opcion> rangos = new ArrayList<>(opciones("rango", todo));
        rangos.sort((a, b) -> Juegos.RANGOS.indexOf(b.valor()) - Juegos.RANGOS.indexOf(a.valor()));
        return new Opciones(juegos, opciones("tribu", todo), rangos, opciones("elemento", todo),
                opciones("comida", todo));
    }

    private List<Opcion> opciones(String campo, Filtro f) {
        return conteo(campo, f).stream().map(c -> new Opcion(c.nombre(), c.nombre(), c.yokai())).toList();
    }

    private List<Conteo> conteo(String campo, Filtro f) {
        String pipeline = "juego".equals(campo)
                ? "[{ $match: \"__FILTRO__\" }, { $group: { _id: \"$juego\", yokai: { $sum: 1 } } }, { $sort: { _id: 1 } }]"
                : Pipelines.porCampo(campo);
        return agregar(pipeline, f).stream().map(d -> new Conteo(d.getString("_id"), n(d, "yokai"))).toList();
    }

    public Resumen resumen(Filtro f) {
        Document r = agregar(Pipelines.RESUMEN, f).get(0);
        List<Document> totales = r.getList("totales", Document.class);
        Document t = totales.isEmpty() ? new Document() : totales.get(0);
        List<Document> zonas = r.getList("zonas", Document.class);
        List<Conteo> porJuego = r.getList("porJuego", Document.class).stream()
                .map(d -> new Conteo(d.getString("_id"), n(d, "yokai"))).toList();
        return new Resumen(n(t, "yokai"), n(t, "jefes"), n(t, "rangoS"), n(t, "soloFusion"), n(t, "tribus"),
                zonas.isEmpty() ? 0 : n(zonas.get(0), "zonas"), porJuego);
    }

    public List<Tribu> tribus(Filtro f) {
        return agregar(Pipelines.TRIBUS, f).stream().map(d -> {
            Document id = d.get("_id", Document.class);
            return new Tribu(id.getString("juego"), id.getString("tribu"), n(d, "yokai"),
                    redondear(((Number) d.get("promedio")).doubleValue()), (int) n(d, "maximo"));
        }).toList();
    }

    public List<Rango> rangos(Filtro f) {
        return agregar(Pipelines.RANGOS, f).stream().map(d -> {
            Document id = d.get("_id", Document.class);
            return new Rango(id.getString("juego"), id.getString("rango"), n(d, "yokai"));
        }).toList();
    }

    /** Cuántos Yo-kai hay de cada rango (los dos juegos juntos). */
    public List<Conteo> rangosTotales(Filtro f) {
        return conteo("rango", f);
    }

    /** Promedio de la suma de estadísticas (sin jefes). */
    public double promedioStats(Filtro f) {
        List<Document> r = agregar(Pipelines.PROMEDIO, f);
        return r.isEmpty() ? 0 : redondear(((Number) r.get(0).get("promedio")).doubleValue());
    }

    public List<Conteo> elementos(Filtro f) {
        return conteo("elemento", f);
    }

    public List<Conteo> comidas(Filtro f) {
        return conteo("comida", f);
    }

    public List<Conteo> zonas(Filtro f, int limite) {
        return agregar(Pipelines.porLista("zonas"), f).stream().limit(limite)
                .map(d -> new Conteo(d.getString("_id"), n(d, "yokai"))).toList();
    }

    public List<Conteo> metodos(Filtro f) {
        return agregar(Pipelines.porLista("metodos"), f).stream()
                .map(d -> new Conteo(d.getString("_id"), n(d, "yokai"))).toList();
    }

    public List<Top> top(Filtro f, int cuantos) {
        int n = Math.max(1, Math.min(cuantos, 10));
        return agregar(Pipelines.TOP, Map.of("__FILTRO__", Filtros.match(f), "__N__", n)).stream()
                .map(d -> new Top(d.getString("_id"), Juegos.nombre(d.getString("_id")),
                        d.getList("yokai", Document.class).stream().map(MetricasService::corto).toList()))
                .toList();
    }

    /** Lista de Yo-kai con búsqueda por nombre (el texto se escapa: no es una expresión regular del usuario). */
    public Pagina<YokaiCorto> yokai(Filtro f, String q, int pagina) {
        Document filtro = Filtros.match(f);
        if (q != null && !q.isBlank()) {
            filtro.append("nombre", new Document("$regex", Pattern.quote(q.trim())).append("$options", "i"));
        }
        int p = Math.max(1, pagina);
        long total = mongo.getCollection(COLECCION).countDocuments(filtro);
        List<YokaiCorto> filas = mongo.getCollection(COLECCION).find(filtro)
                .sort(new Document("juego", 1).append("esJefe", 1).append("numero", 1).append("_id", 1))
                .skip((p - 1) * POR_PAGINA).limit(POR_PAGINA)
                .map(MetricasService::corto).into(new ArrayList<>());
        return new Pagina<>(total, p, POR_PAGINA, filas);
    }

    static YokaiCorto corto(Document d) {
        return new YokaiCorto(d.getString("_id"), d.getString("juego"), d.getInteger("numero"),
                d.getString("nombre"), d.getString("imagen"), d.getString("tribu"), d.getString("rango"),
                d.getString("elemento"), d.getString("comida"), d.getInteger("totalStats"),
                d.getList("zonas", String.class, List.of()), d.getList("metodos", String.class, List.of()));
    }

    public Salud salud() {
        Document info = mongo.executeCommand("{ buildInfo: 1 }");
        Map<String, Long> porJuego = new LinkedHashMap<>();
        for (String juego : Juegos.TODOS) {
            porJuego.put(juego, repo.countByJuego(juego));
        }
        return new Salud(true, info.getString("version"), mongo.getDb().getName(), repo.count(), porJuego);
    }
}
