package pe.yokaibi.service;

import static pe.yokaibi.service.MetricasService.num;
import static pe.yokaibi.service.MetricasService.unir;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.yokaibi.dto.Dtos.Hallazgo;
import pe.yokaibi.dto.Dtos.JuegoComparado;
import pe.yokaibi.dto.Dtos.Tribu;
import pe.yokaibi.dto.Filtro;

/** Las respuestas a las cuatro preguntas de negocio, escritas con los números de los filtros actuales. */
@Service
@RequiredArgsConstructor
public class HallazgosService {
    private final ComparativoService comparativo;

    public List<Hallazgo> hallazgos(Filtro f) {
        List<String> alcance = f.juegosEnAlcance();
        List<JuegoComparado> juegos = comparativo.comparar(f).stream()
                .filter(j -> alcance.contains(j.juego()) && j.yokai() > 0).toList();
        List<Hallazgo> h = new ArrayList<>();
        if (juegos.isEmpty()) {
            return h;
        }

        List<String> tribus = new ArrayList<>();
        for (JuegoComparado j : juegos) {
            Filtro fj = f.conJuego(j.juego());
            List<Tribu> fuertes = comparativo.tribusMasFuertes(fj);
            List<Tribu> debiles = comparativo.tribusMasDebiles(fj);
            if (fuertes.isEmpty()) {
                continue;
            }
            String texto = "en " + j.nombre() + ", " + (fuertes.size() > 1
                    ? unir(nombres(fuertes)) + " empatan como las tribus más fuertes"
                    : "la tribu más fuerte es " + fuertes.get(0).tribu())
                    + " (" + num(fuertes.get(0).promedio()) + " de promedio de stats)";
            if (!debiles.isEmpty() && !nombres(fuertes).containsAll(nombres(debiles))) {
                texto += " y " + (debiles.size() > 1 ? unir(nombres(debiles)) + " son las más débiles"
                        : "la " + debiles.get(0).tribu() + " es la más débil") + " (" + num(debiles.get(0).promedio()) + ")";
            }
            tribus.add(texto);
        }
        if (!tribus.isEmpty()) {
            h.add(new Hallazgo("shield", "¿Qué tribu es la más fuerte?", mayuscula(String.join("; ", tribus)) + "."));
        }

        if (juegos.size() == 2) {
            JuegoComparado a = juegos.get(0);
            JuegoComparado b = juegos.get(1);
            h.add(new Hallazgo("crown", "Rangos", "Los Yo-kai de rango S pasan de " + a.rangoS() + " en " + a.nombre()
                    + " a " + b.rangoS() + " en " + b.nombre() + ": de " + num(a.porcentajeS()) + " % a "
                    + num(b.porcentajeS()) + " % de los Yo-kai con rango."));
        } else {
            JuegoComparado a = juegos.get(0);
            h.add(new Hallazgo("crown", "Rangos", "En " + a.nombre() + " hay " + a.rangoS() + " Yo-kai de rango S ("
                    + num(a.porcentajeS()) + " % del total)."));
        }

        h.add(new Hallazgo("utensils", "¿Qué comida conviene llevar?", porJuego(juegos,
                j -> j.comidaTop() == null || j.comidaTop().isEmpty() ? null
                        : j.comidaTop() + " (" + j.comidaTopYokai() + (j.comidaTop().contains(" y ") ? " cada una)" : ")"),
                "la comida que más Yo-kai aceptan es ")));

        h.add(new Hallazgo("map-pin", "¿En qué zona aparecen más?", porJuego(juegos,
                j -> j.zonaTop() == null ? null : j.zonaTop() + " (" + j.zonaTopYokai() + " Yo-kai)",
                "la zona donde más Yo-kai se consiguen es ")));

        long fusion = juegos.stream().mapToLong(JuegoComparado::soloFusion).sum();
        if (fusion > 0) {
            JuegoComparado mayor = juegos.stream().max((x, y) -> Long.compare(x.soloFusion(), y.soloFusion()))
                    .orElseThrow();
            String otros = juegos.stream().filter(j -> j != mayor)
                    .map(j -> " (en " + j.nombre() + ", " + j.soloFusion() + ")").findFirst().orElse("");
            h.add(new Hallazgo("merge", "¿Qué cambió?", mayor.soloFusion() + " Yo-kai de " + mayor.nombre()
                    + " solo se consiguen por fusión" + otros + "."));
        }
        return h;
    }

    private static List<String> nombres(List<Tribu> tribus) {
        return tribus.stream().map(Tribu::tribu).toList();
    }

    /** «En YW1 la comida… es X; en YW3, Y.» */
    private static String porJuego(List<JuegoComparado> juegos, Function<JuegoComparado, String> valor, String frase) {
        List<String> partes = new ArrayList<>();
        for (JuegoComparado j : juegos) {
            String v = valor.apply(j);
            if (v != null) {
                partes.add(partes.isEmpty() ? "en " + j.nombre() + " " + frase + v : "en " + j.nombre() + ", " + v);
            }
        }
        return partes.isEmpty() ? "Sin datos con estos filtros." : mayuscula(String.join("; ", partes)) + ".";
    }

    private static String mayuscula(String texto) {
        return texto.isEmpty() ? texto : Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

}
