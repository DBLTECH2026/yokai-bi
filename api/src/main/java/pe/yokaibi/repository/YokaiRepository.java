package pe.yokaibi.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import pe.yokaibi.model.Yokai;

/** Spring Data arma cada consulta a partir del nombre del método. */
public interface YokaiRepository extends MongoRepository<Yokai, String> {
    long countByJuego(String juego);

    long countByJuegoAndRango(String juego, String rango);

    long countByJuegoAndSoloFusionTrue(String juego);

    Optional<Yokai> findFirstByJuegoAndEsJefeFalseOrderByTotalStatsDesc(String juego);
}
