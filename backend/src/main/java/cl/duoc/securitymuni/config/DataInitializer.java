package cl.duoc.securitymuni.config;

import cl.duoc.securitymuni.model.CasoSeguridad;
import cl.duoc.securitymuni.model.Usuario;
import cl.duoc.securitymuni.repository.CasoSeguridadRepository;
import cl.duoc.securitymuni.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Semilla inicial para poblar cuenta demo `admin` y reportes de San Joaquín si MySQL está vacío.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepo;
    private final CasoSeguridadRepository casoRepo;
    private final PasswordEncoder codificadorClave;

    public DataInitializer(
            UsuarioRepository usuarioRepo,
            CasoSeguridadRepository casoRepo,
            PasswordEncoder codificadorClave
    ) {
        this.usuarioRepo = usuarioRepo;
        this.casoRepo = casoRepo;
        this.codificadorClave = codificadorClave;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepo.count() == 0) {
            Usuario cuentaDemo = new Usuario(
                    "admin",
                    "Seguridad Municipal",
                    "Chilena",
                    "+56225550000",
                    "admin@sanjoaquin.cl",
                    35,
                    codificadorClave.encode("123"),
                    true,
                    true
            );
            usuarioRepo.save(cuentaDemo);
        }

        if (casoRepo.count() == 0) {
            casoRepo.saveAll(List.of(
                    new CasoSeguridad(
                            "CASO-001",
                            "Intento de robo en Av. Las Industrias",
                            "Individuo sospechoso intentó forzar la chapa de un vehículo estacionado frente al N° 4500.",
                            "ROBO",
                            -33.4831,
                            -70.6272,
                            null,
                            "Pendiente"
                    ),
                    new CasoSeguridad(
                            "CASO-002",
                            "Ruidos molestos en pasaje Los Olivos",
                            "Música a alto volumen y alteración del orden público pasadas las 02:00 AM.",
                            "RUIDOS_MOLESTOS",
                            -33.4880,
                            -70.6210,
                            null,
                            "En evaluación"
                    ),
                    new CasoSeguridad(
                            "CASO-003",
                            "Colisión leve en Av. Santa Rosa",
                            "Choque por alcance en la intersección con Salvador Allende. Sin heridos graves.",
                            "ACCIDENTE",
                            -33.4910,
                            -70.6350,
                            null,
                            "Pendiente"
                    )
            ));
        }
    }
}
