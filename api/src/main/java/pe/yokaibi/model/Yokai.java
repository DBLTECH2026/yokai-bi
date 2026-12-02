package pe.yokaibi.model;

import java.util.List;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Un Yo-kai: un documento de la colección «yokai». Todo va junto en el mismo documento:
 * sus datos, sus estadísticas y la lista de lugares donde aparece.
 */
@Data
@Document("yokai")
public class Yokai {
    @Id
    private String id;            // «YW1-001»
    private String juego;         // YW1 | YW3
    private String juegoNombre;
    private Integer numero;
    private String nombre;
    private String imagen;        // © Level-5, uso académico
    private String descripcion;
    private String tribu;
    private boolean esJefe;
    private String rango;         // E, D, C, B, A, S (los jefes no tienen)
    private String elemento;
    private String debilidad;
    private String comida;
    private Stats stats;
    private Integer totalStats;
    private Accion habilidad;
    private Accion ataque;
    private Accion tecnica;
    private Accion almaTotal;
    private List<String> lugares;
    private List<String> zonas;
    private List<String> metodos;
    private boolean soloFusion;

    @Data
    public static class Stats {
        private int pv;
        private int fue;
        private int esp;
        private int def;
        private int vel;
    }

    @Data
    public static class Accion {
        private String nombre;
        private String poder;
        private String descripcion;
    }
}
