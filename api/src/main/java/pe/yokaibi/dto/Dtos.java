package pe.yokaibi.dto;

import java.util.List;
import java.util.Map;

/** Respuestas JSON de la API. */
public final class Dtos {
    private Dtos() {
    }

    public record Opcion(String valor, String etiqueta, long yokai) {
    }

    public record Opciones(List<Opcion> juegos, List<Opcion> tribus, List<Opcion> rangos, List<Opcion> elementos,
                           List<Opcion> comidas) {
    }

    public record Conteo(String nombre, long yokai) {
    }

    public record Resumen(long yokai, long jefes, long rangoS, long soloFusion, long tribus, long zonas,
                          List<Conteo> porJuego) {
    }

    /** Fuerza de una tribu: promedio de la suma de sus 5 estadísticas (sin jefes). */
    public record Tribu(String juego, String tribu, long yokai, double promedio, int maximo) {
    }

    public record Rango(String juego, String rango, long yokai) {
    }

    public record YokaiCorto(String id, String juego, Integer numero, String nombre, String imagen, String tribu,
                             String rango, String elemento, String comida, Integer totalStats, List<String> zonas,
                             List<String> metodos) {
    }

    public record Top(String juego, String nombre, List<YokaiCorto> yokai) {
    }

    public record JuegoComparado(String juego, String nombre, long yokai, long rangoS, double porcentajeS,
                                 long soloFusion, String comidaTop, long comidaTopYokai, String tribuTop,
                                 double tribuTopPromedio, String zonaTop, long zonaTopYokai, double promedioStats) {
    }

    /** Un «filtro inteligente»: lo que más sobresale, con el filtro que lo aísla (se aplica con un clic). */
    public record Destacado(String clave, String icono, String titulo, String valor, String detalle,
                            Map<String, List<String>> filtro) {
    }

    public record Hallazgo(String icono, String titulo, String texto) {
    }

    public record Pagina<T>(long total, int pagina, int porPagina, List<T> filas) {
    }

    public record Salud(boolean ok, String mongo, String baseDatos, long yokai, Map<String, Long> porJuego) {
    }
}
