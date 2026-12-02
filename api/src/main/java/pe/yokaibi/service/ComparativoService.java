package pe.yokaibi.service;

import static pe.yokaibi.service.MetricasService.empatados;
import static pe.yokaibi.service.MetricasService.unir;

import java.util.ArrayList;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.yokaibi.dto.Dtos.Conteo;
import pe.yokaibi.dto.Dtos.JuegoComparado;
import pe.yokaibi.dto.Dtos.Resumen;
import pe.yokaibi.dto.Dtos.Tribu;
import pe.yokaibi.dto.Filtro;
import pe.yokaibi.dto.Juegos;

/** Yo-kai Watch 1 contra Yo-kai Watch 3, con los demás filtros aplicados (el de juego se ignora). */
@Service
@RequiredArgsConstructor
public class ComparativoService {
    /** Para hablar de «la tribu más fuerte» solo se toman tribus con al menos estos Yo-kai. */
    static final int MINIMO_TRIBU = 10;

    private final MetricasService metricas;

    public List<JuegoComparado> comparar(Filtro f) {
        List<JuegoComparado> salida = new ArrayList<>();
        for (String juego : Juegos.TODOS) {
            Filtro fj = f.conJuego(juego);
            Resumen r = metricas.resumen(fj);
            long sinJefes = r.yokai() - r.jefes();
            List<Conteo> comidas = empatados(metricas.comidas(fj), Conteo::yokai);
            List<Tribu> fuertes = tribusMasFuertes(fj);
            List<Conteo> zonas = metricas.zonas(fj, 1);
            salida.add(new JuegoComparado(juego, Juegos.nombre(juego), r.yokai(), r.rangoS(),
                    sinJefes == 0 ? 0 : MetricasService.redondear(r.rangoS() * 100.0 / sinJefes), r.soloFusion(),
                    unir(comidas.stream().map(Conteo::nombre).toList()),
                    comidas.isEmpty() ? 0 : comidas.get(0).yokai(),
                    unir(fuertes.stream().map(Tribu::tribu).toList()),
                    fuertes.isEmpty() ? 0 : fuertes.get(0).promedio(),
                    zonas.isEmpty() ? null : zonas.get(0).nombre(), zonas.isEmpty() ? 0 : zonas.get(0).yokai(),
                    metricas.promedioStats(fj)));
        }
        return salida;
    }

    /** Tribus que empatan en el primer lugar de fuerza (con al menos MINIMO_TRIBU Yo-kai). */
    public List<Tribu> tribusMasFuertes(Filtro fj) {
        return empatados(grandes(fj), Tribu::promedio);
    }

    public List<Tribu> tribusMasDebiles(Filtro fj) {
        return empatados(grandes(fj), t -> -t.promedio());
    }

    private List<Tribu> grandes(Filtro fj) {
        return metricas.tribus(fj).stream().filter(t -> t.yokai() >= MINIMO_TRIBU).toList();
    }
}
