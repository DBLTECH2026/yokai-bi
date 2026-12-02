package pe.yokaibi.service;

import static pe.yokaibi.service.MetricasService.empatados;
import static pe.yokaibi.service.MetricasService.num;
import static pe.yokaibi.service.MetricasService.unir;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.yokaibi.dto.Dtos.Conteo;
import pe.yokaibi.dto.Dtos.Destacado;
import pe.yokaibi.dto.Dtos.Top;
import pe.yokaibi.dto.Dtos.Tribu;
import pe.yokaibi.dto.Dtos.YokaiCorto;
import pe.yokaibi.dto.Filtro;

/**
 * «Filtros inteligentes»: lo que más sobresale con los filtros actuales. Cada destacado trae el filtro que lo
 * aísla, así el dashboard puede aplicarlo con un clic (p. ej. «Comida más aceptada: Carne» → comidas=Carne).
 */
@Service
@RequiredArgsConstructor
public class DestacadosService {
    private final MetricasService metricas;
    private final ComparativoService comparativo;

    public List<Destacado> destacados(Filtro f) {
        List<Destacado> d = new ArrayList<>();
        for (String juego : f.juegosEnAlcance()) {
            Filtro fj = f.conJuego(juego);
            List<Tribu> fuertes = comparativo.tribusMasFuertes(fj);
            if (!fuertes.isEmpty()) {
                List<String> nombres = fuertes.stream().map(Tribu::tribu).toList();
                d.add(new Destacado("tribu-" + juego, "shield", "Tribu más fuerte · " + juego, unir(nombres),
                        num(fuertes.get(0).promedio()) + " de promedio de stats" + (nombres.size() > 1 ? " (empate)" : ""),
                        Map.of("juegos", List.of(juego), "tribus", nombres)));
            }
            List<Top> top = metricas.top(fj, 1);
            if (!top.isEmpty() && !top.get(0).yokai().isEmpty()) {
                YokaiCorto y = top.get(0).yokai().get(0);
                d.add(new Destacado("fuerte-" + juego, "swords", "Yo-kai más fuerte · " + juego, y.nombre(),
                        "Rango " + y.rango() + " · " + y.totalStats() + " de stats · " + y.tribu(),
                        Map.of("juegos", List.of(juego), "rangos", List.of(y.rango()))));
            }
        }

        List<Conteo> comidas = empatados(metricas.comidas(f), Conteo::yokai);
        if (!comidas.isEmpty()) {
            List<String> nombres = comidas.stream().map(Conteo::nombre).toList();
            d.add(new Destacado("comida", "utensils", "Comida más aceptada", unir(nombres),
                    comidas.get(0).yokai() + " Yo-kai" + (nombres.size() > 1 ? " cada una" : ""),
                    Map.of("comidas", nombres)));
        }
        metricas.zonas(f, 1).stream().findFirst().ifPresent(z -> d.add(new Destacado("zona", "map-pin",
                "Zona con más Yo-kai", z.nombre(), z.yokai() + " Yo-kai se consiguen ahí", Map.of())));
        metricas.rangosTotales(f).stream().findFirst().ifPresent(r -> d.add(new Destacado("rango", "crown",
                "Rango más común", "Rango " + r.nombre(), r.yokai() + " Yo-kai", Map.of("rangos", List.of(r.nombre())))));
        metricas.elementos(f).stream().findFirst().ifPresent(e -> d.add(new Destacado("elemento", "flame",
                "Elemento más común", e.nombre(), e.yokai() + " Yo-kai", Map.of("elementos", List.of(e.nombre())))));
        return d;
    }
}
