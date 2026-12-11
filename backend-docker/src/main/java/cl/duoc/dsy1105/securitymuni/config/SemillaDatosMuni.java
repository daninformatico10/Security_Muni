package cl.duoc.dsy1105.securitymuni.config;

import cl.duoc.dsy1105.securitymuni.entity.CasoEntidad;
import cl.duoc.dsy1105.securitymuni.entity.UsuarioEntidad;
import cl.duoc.dsy1105.securitymuni.repo.CasoJpaRepo;
import cl.duoc.dsy1105.securitymuni.repo.UsuarioJpaRepo;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Inicializador de datos sinteticos/anonimizados para demostracion academica (Ley 21.719 / Duoc UC).
 */
@Component
public class SemillaDatosMuni implements CommandLineRunner {

    private final UsuarioJpaRepo usuarioRepo;
    private final CasoJpaRepo casoRepo;
    private final PasswordEncoder bcrypt;

    public SemillaDatosMuni(UsuarioJpaRepo usuarioRepo, CasoJpaRepo casoRepo, PasswordEncoder bcrypt) {
        this.usuarioRepo = usuarioRepo;
        this.casoRepo = casoRepo;
        this.bcrypt = bcrypt;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepo.count() == 0) {
            usuarioRepo.saveAll(List.of(
                    new UsuarioEntidad(
                            "admin",
                            "Central Seguridad",
                            "Chilena",
                            "+56225550000",
                            "admin@munisanjoaquin.demo",
                            34,
                            bcrypt.encode("123"),
                            true,
                            true
                    ),
                    new UsuarioEntidad(
                            "Inspector Turno 01",
                            "Patrulla Preventiva",
                            "Chilena",
                            "+56900001111",
                            "inspector01@munisanjoaquin.demo",
                            29,
                            bcrypt.encode("Muni2026"),
                            true,
                            true
                    )
            ));
        }

        if (casoRepo.count() == 0) {
            long base = System.currentTimeMillis();
            casoRepo.saveAll(List.of(
                    new CasoEntidad(
                            "CASO-101",
                            "Vehiculo sospechoso en Av. Las Industrias",
                            "Reporte vecinal anonimizado: automovil sin patente detenido frente a acceso peatonal del sector norte.",
                            "ROBO",
                            -33.4831,
                            -70.6272,
                            null,
                            "Pendiente",
                            "11/12/2026 11:40",
                            base + 400
                    ),
                    new CasoEntidad(
                            "CASO-102",
                            "Ruidos molestos en plaza interior Los Olivos",
                            "Aviso preventivo nocturno por musica amplificada en espacio publico. Patrulla municipal en desplazamiento.",
                            "RUIDOS_MOLESTOS",
                            -33.4880,
                            -70.6210,
                            null,
                            "En Proceso",
                            "11/12/2026 10:15",
                            base + 300
                    ),
                    new CasoEntidad(
                            "CASO-103",
                            "Alcance vehicular leve en Av. Santa Rosa",
                            "Colision menor en esquina Salvador Allende sin lesionados. Transito regulado y despejado por movil comunal.",
                            "ACCIDENTE",
                            -33.4910,
                            -70.6350,
                            null,
                            "Resuelto",
                            "11/12/2026 09:05",
                            base + 200
                    ),
                    new CasoEntidad(
                            "CASO-104",
                            "Mascota extraviada con collar en Parque La Castrina",
                            "Canino mediano encontrado por vecinos cerca del acceso oriente. Se coordina lectura de microchip.",
                            "PERRO_PERDIDO",
                            -33.4954,
                            -70.6195,
                            null,
                            "En Proceso",
                            "10/12/2026 18:30",
                            base + 100
                    )
            ));
        }
    }
}
