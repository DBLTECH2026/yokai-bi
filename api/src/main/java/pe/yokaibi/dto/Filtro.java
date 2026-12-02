package pe.yokaibi.dto;

import java.util.List;

/**
 * Filtros múltiples del dashboard. Llegan por la URL, por ejemplo:
 * {@code ?juegos=YW1&tribus=Valiente,Robusta&rangos=S&elementos=Fuego&comidas=Carne}.
 * Una lista vacía significa «todos».
 */
public record Filtro(List<String> juegos, List<String> tribus, List<String> rangos, List<String> elementos,
                     List<String> comidas) {

    public Filtro {
        juegos = limpio(juegos);
        tribus = limpio(tribus);
        rangos = limpio(rangos);
        elementos = limpio(elementos);
        comidas = limpio(comidas);
    }

    private static List<String> limpio(List<String> valores) {
        return valores == null ? List.of()
                : valores.stream().map(String::trim).filter(v -> !v.isEmpty()).distinct().toList();
    }

    public static Filtro todo() {
        return new Filtro(null, null, null, null, null);
    }

    public static Filtro deJuego(String juego) {
        return new Filtro(List.of(juego), null, null, null, null);
    }

    /** El mismo filtro pero para un solo juego (para comparar YW1 contra YW3). */
    public Filtro conJuego(String juego) {
        return new Filtro(List.of(juego), tribus, rangos, elementos, comidas);
    }

    /** Juegos que entran en el filtro (vacío = los dos). */
    public List<String> juegosEnAlcance() {
        return juegos.isEmpty() ? Juegos.TODOS : Juegos.TODOS.stream().filter(juegos::contains).toList();
    }
}
