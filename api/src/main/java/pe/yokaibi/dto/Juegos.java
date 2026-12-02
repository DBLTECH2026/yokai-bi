package pe.yokaibi.dto;

import java.util.List;
import java.util.Map;

/** Los dos juegos del proyecto. */
public final class Juegos {
    public static final List<String> TODOS = List.of("YW1", "YW3");
    public static final Map<String, String> NOMBRES = Map.of("YW1", "Yo-kai Watch 1", "YW3", "Yo-kai Watch 3");
    public static final List<String> RANGOS = List.of("E", "D", "C", "B", "A", "S");

    private Juegos() {
    }

    public static String nombre(String juego) {
        return NOMBRES.getOrDefault(juego, juego);
    }
}
