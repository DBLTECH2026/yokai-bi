package pe.yokaibi.controller;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.yokaibi.dto.Dtos.Conteo;
import pe.yokaibi.dto.Dtos.Destacado;
import pe.yokaibi.dto.Dtos.Hallazgo;
import pe.yokaibi.dto.Dtos.JuegoComparado;
import pe.yokaibi.dto.Dtos.Opciones;
import pe.yokaibi.dto.Dtos.Pagina;
import pe.yokaibi.dto.Dtos.Rango;
import pe.yokaibi.dto.Dtos.Resumen;
import pe.yokaibi.dto.Dtos.Top;
import pe.yokaibi.dto.Dtos.Tribu;
import pe.yokaibi.dto.Dtos.YokaiCorto;
import pe.yokaibi.dto.Filtro;
import pe.yokaibi.service.ComparativoService;
import pe.yokaibi.service.DestacadosService;
import pe.yokaibi.service.HallazgosService;
import pe.yokaibi.service.MetricasService;

/**
 * Endpoints del dashboard. Todos aceptan los mismos filtros por la URL (Spring los arma en un Filtro):
 * juegos, tribus, rangos, elementos y comidas. Sin filtros = los 997 Yo-kai.
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class BiController {
    private final MetricasService metricas;
    private final ComparativoService comparativo;
    private final DestacadosService destacados;
    private final HallazgosService hallazgos;

    @GetMapping("/opciones")
    public Opciones opciones() {
        return metricas.opciones();
    }

    @GetMapping("/resumen")
    public Resumen resumen(@ModelAttribute Filtro filtro) {
        return metricas.resumen(filtro);
    }

    @GetMapping("/destacados")
    public List<Destacado> destacados(@ModelAttribute Filtro filtro) {
        return destacados.destacados(filtro);
    }

    @GetMapping("/tribus")
    public List<Tribu> tribus(@ModelAttribute Filtro filtro) {
        return metricas.tribus(filtro);
    }

    @GetMapping("/rangos")
    public List<Rango> rangos(@ModelAttribute Filtro filtro) {
        return metricas.rangos(filtro);
    }

    @GetMapping("/elementos")
    public List<Conteo> elementos(@ModelAttribute Filtro filtro) {
        return metricas.elementos(filtro);
    }

    @GetMapping("/comidas")
    public List<Conteo> comidas(@ModelAttribute Filtro filtro) {
        return metricas.comidas(filtro);
    }

    @GetMapping("/zonas")
    public List<Conteo> zonas(@ModelAttribute Filtro filtro, @RequestParam(defaultValue = "10") int limite) {
        return metricas.zonas(filtro, Math.max(1, Math.min(limite, 60)));
    }

    @GetMapping("/metodos")
    public List<Conteo> metodos(@ModelAttribute Filtro filtro) {
        return metricas.metodos(filtro);
    }

    @GetMapping("/top")
    public List<Top> top(@ModelAttribute Filtro filtro, @RequestParam(defaultValue = "5") int n) {
        return metricas.top(filtro, n);
    }

    @GetMapping("/comparativo")
    public List<JuegoComparado> comparativo(@ModelAttribute Filtro filtro) {
        return comparativo.comparar(filtro);
    }

    @GetMapping("/hallazgos")
    public List<Hallazgo> hallazgos(@ModelAttribute Filtro filtro) {
        return hallazgos.hallazgos(filtro);
    }

    @GetMapping("/yokai")
    public Pagina<YokaiCorto> yokai(@ModelAttribute Filtro filtro, @RequestParam(required = false) String q,
                                    @RequestParam(defaultValue = "1") int pagina) {
        return metricas.yokai(filtro, q, pagina);
    }
}
