package pe.yokaibi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Servidor de Yo-kai BI: una API REST en Spring Boot que consulta MongoDB y responde JSON al cliente web. */
@SpringBootApplication
public class YokaiBiApplication {

	public static void main(String[] args) {
		SpringApplication.run(YokaiBiApplication.class, args);
	}

}
