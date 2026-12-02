package pe.yokaibi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** La API es pública y recibe los filtros por la URL, igual que en el ejemplo del curso. */
@SpringBootTest(properties = "spring.mongodb.uri=mongodb://127.0.0.1:27017/yokai_bi_test")
@AutoConfigureMockMvc
class ApiPublicaTest extends BaseMongoTest {
    @Autowired
    MockMvc mvc;

    @Override
    protected Path datos() {
        return Path.of("..", "datos", "muestra", "yokai.json");
    }

    @Test
    void resumenConVariosFiltrosEnLaUrl() throws Exception {
        mvc.perform(get("/api/resumen").param("juegos", "YW1,YW3").param("rangos", "S,A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.yokai").isNumber())
                .andExpect(jsonPath("$.porJuego.length()").value(2));
    }

    @Test
    void opcionesListaLosValoresDeCadaFiltro() throws Exception {
        mvc.perform(get("/api/opciones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.juegos.length()").value(2))
                .andExpect(jsonPath("$.rangos[0].valor").value("S"));
    }

    @Test
    void juegoORangoInvalidoEs400() throws Exception {
        mvc.perform(get("/api/resumen").param("juegos", "YW9")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/tribus").param("rangos", "Z")).andExpect(status().isBadRequest());
    }

    @Test
    void saludMuestraLaVersionDeMongo() throws Exception {
        mvc.perform(get("/api/salud"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mongo").value(Matchers.startsWith("8.")))
                .andExpect(jsonPath("$.baseDatos").value("yokai_bi_test"));
    }
}
