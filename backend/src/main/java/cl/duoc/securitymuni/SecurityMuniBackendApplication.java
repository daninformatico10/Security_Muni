package cl.duoc.securitymuni;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del microservicio REST Spring Boot para Security Muni.
 */
@SpringBootApplication
public class SecurityMuniBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecurityMuniBackendApplication.class, args);
    }
}
