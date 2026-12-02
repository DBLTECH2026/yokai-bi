package pe.yokaibi;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.bson.BsonDocument;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import pe.yokaibi.dto.Dtos.Conteo;
import pe.yokaibi.dto.Dtos.Resumen;
import pe.yokaibi.dto.Dtos.Tribu;
import pe.yokaibi.dto.Filtro;
import pe.yokaibi.repository.YokaiRepository;
import pe.yokaibi.service.MetricasService;

/** Cada pipeline se compara con el mismo cálculo hecho en Java sobre la muestra (datos/muestra/yokai.json). */
@SpringBootTest(properties = "spring.mongodb.uri=mongodb://127.0.0.1:27017/yokai_bi_test")
class MetricasServiceTest extends BaseMongoTest {
    @Autowired
    MetricasService metricas;
    @Autowired
    YokaiRepository repo;

    @Override
    protected Path datos() {
        return Path.of("..", "datos", "muestra", "yokai.json");
    }

    @Test
    void resumenCuadraConJava() {
        Resumen r = metricas.resumen(Filtro.todo());
        assertThat(r.yokai()).isEqualTo(docs().size());
        assertThat(r.jefes()).isEqualTo(contar(d -> d.getBoolean("esJefe").getValue()));
        assertThat(r.rangoS()).isEqualTo(contar(d -> "S".equals(texto(d, "rango"))));
        assertThat(r.soloFusion()).isEqualTo(contar(d -> d.getBoolean("soloFusion").getValue()));
    }

    @Test
    void countByJuegoDeSpringDataCuadraConElPipeline() {
        Map<String, Long> pipeline = metricas.resumen(Filtro.todo()).porJuego().stream()
                .collect(Collectors.toMap(Conteo::nombre, Conteo::yokai));
        assertThat(repo.countByJuego("YW1")).isEqualTo(pipeline.get("YW1")).isEqualTo(contar(juego("YW1")));
        assertThat(repo.countByJuego("YW3")).isEqualTo(pipeline.get("YW3")).isEqualTo(contar(juego("YW3")));
    }

    @Test
    void filtrosMultiplesSeCombinan() {
        Filtro f = new Filtro(List.of("YW3"), null, List.of("S", "A"), null, null);
        assertThat(metricas.resumen(f).yokai())
                .isEqualTo(contar(juego("YW3").and(d -> "S".equals(texto(d, "rango")) || "A".equals(texto(d, "rango")))));
    }

    @Test
    void promedioDeTribuCuadraConJava() {
        for (Tribu t : metricas.tribus(Filtro.todo())) {
            double java = docs().stream().filter(juego(t.juego()).and(sinJefes()))
                    .filter(d -> t.tribu().equals(texto(d, "tribu")))
                    .mapToInt(d -> d.getInt32("totalStats").getValue()).average().orElseThrow();
            assertThat(t.promedio()).isEqualTo(Math.round(java * 10) / 10.0);
        }
    }

    @Test
    void comidasCuadranConJava() {
        for (Conteo c : metricas.comidas(Filtro.todo())) {
            assertThat(c.yokai()).isEqualTo(contar(d -> c.nombre().equals(texto(d, "comida"))));
        }
    }

    @Test
    void zonasCuentanYokaiDistintos() {
        Conteo top = metricas.zonas(Filtro.todo(), 1).get(0);
        assertThat(top.yokai()).isEqualTo(contar(d -> d.getArray("zonas").stream()
                .anyMatch(z -> z.asString().getValue().equals(top.nombre()))));
    }

    @Test
    void topOrdenaPorEstadisticas() {
        int maximo = docs().stream().filter(juego("YW1").and(sinJefes()))
                .mapToInt(d -> d.getInt32("totalStats").getValue()).max().orElseThrow();
        var top = metricas.top(Filtro.deJuego("YW1"), 3).get(0).yokai();
        assertThat(top).hasSize(3);
        assertThat(top.get(0).totalStats()).isEqualTo(maximo);
    }

    @Test
    void busquedaEsTextoLiteralNoRegex() {
        assertThat(metricas.yokai(Filtro.todo(), ".*", 1).total()).isZero();
        BsonDocument primero = docs().get(0);
        String nombre = texto(primero, "nombre");
        assertThat(metricas.yokai(Filtro.todo(), nombre.toUpperCase(), 1).filas())
                .anyMatch(y -> Objects.equals(y.nombre(), nombre));
    }
}
