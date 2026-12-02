package pe.yokaibi.service;

import java.util.List;

import org.bson.Document;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import pe.yokaibi.dto.Filtro;
import pe.yokaibi.dto.Juegos;

/** Traduce el Filtro del dashboard a un $match de MongoDB. */
public final class Filtros {
    private Filtros() {
    }

    public static void validar(Filtro f) {
        for (String juego : f.juegos()) {
            if (!Juegos.TODOS.contains(juego)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "juego debe ser YW1 o YW3: " + juego);
            }
        }
        for (String rango : f.rangos()) {
            if (!Juegos.RANGOS.contains(rango)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "rango debe ir de E a S: " + rango);
            }
        }
    }

    private static Document en(List<String> valores) {
        return new Document("$in", valores);
    }

    /** { juego: {$in: [...]}, tribu: {$in: [...]}, ... } solo con los filtros que llegaron. */
    public static Document match(Filtro f) {
        validar(f);
        Document d = new Document();
        if (!f.juegos().isEmpty()) {
            d.append("juego", en(f.juegos()));
        }
        if (!f.tribus().isEmpty()) {
            d.append("tribu", en(f.tribus()));
        }
        if (!f.rangos().isEmpty()) {
            d.append("rango", en(f.rangos()));
        }
        if (!f.elementos().isEmpty()) {
            d.append("elemento", en(f.elementos()));
        }
        if (!f.comidas().isEmpty()) {
            d.append("comida", en(f.comidas()));
        }
        return d;
    }
}
