package pe.yokaibi;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import pe.yokaibi.dto.Dtos.JuegoComparado;
import pe.yokaibi.dto.Filtro;
import pe.yokaibi.repository.YokaiRepository;
import pe.yokaibi.service.ComparativoService;

/**
 * Los números que se cuentan en el video, con los 997 Yo-kai reales (datos/yokai.json, lo genera el ETL).
 * Si el archivo no está (por ejemplo, recién clonado), la prueba se salta.
 */
@SpringBootTest(properties = "spring.mongodb.uri=mongodb://127.0.0.1:27017/yokai_bi_test_reales")
class DatosRealesTest extends BaseMongoTest {
    private static final Path DATOS = Path.of("..", "datos", "yokai.json");

    @Autowired
    YokaiRepository repo;
    @Autowired
    ComparativoService comparativo;

    @BeforeAll
    static void hayDatos() {
        Assumptions.assumeTrue(Files.exists(DATOS), "falta datos/yokai.json: corre el ETL");
    }

    @Override
    protected Path datos() {
        return DATOS;
    }

    @Test
    void totalesPorJuego() {
        assertThat(repo.count()).isEqualTo(997);
        assertThat(repo.countByJuego("YW1")).isEqualTo(245);
        assertThat(repo.countByJuego("YW3")).isEqualTo(752);
    }

    @Test
    void rangoSYFusion() {
        assertThat(repo.countByJuegoAndRango("YW1", "S")).isEqualTo(42);
        assertThat(repo.countByJuegoAndRango("YW3", "S")).isEqualTo(163);
        assertThat(repo.countByJuegoAndSoloFusionTrue("YW3")).isEqualTo(79);
    }

    @Test
    void hallazgosDeYokaiWatch1() {
        var yw1 = Filtro.deJuego("YW1");
        assertThat(comparativo.tribusMasFuertes(yw1)).extracting("tribu").containsExactlyInAnyOrder("Robusta", "Valiente");
        assertThat(comparativo.tribusMasFuertes(yw1).get(0).promedio()).isEqualTo(148.8);
        assertThat(comparativo.tribusMasDebiles(yw1)).extracting("tribu").containsExactly("Misteriosa");
        assertThat(repo.findFirstByJuegoAndEsJefeFalseOrderByTotalStatsDesc("YW1").orElseThrow().getNombre())
                .isEqualTo("Gilgaros");
    }

    @Test
    void comidaYZonaDeCadaJuego() {
        List<JuegoComparado> c = comparativo.comparar(Filtro.todo());
        JuegoComparado yw1 = c.get(0);
        JuegoComparado yw3 = c.get(1);
        assertThat(yw1.comidaTop()).contains("Verduras").contains("Mariscos");
        assertThat(yw1.comidaTopYokai()).isEqualTo(24);
        assertThat(yw1.zonaTop()).isEqualTo("Monte Wildwood");
        assertThat(yw3.comidaTop()).isEqualTo("Carne");
        assertThat(yw3.comidaTopYokai()).isEqualTo(48);
    }
}
