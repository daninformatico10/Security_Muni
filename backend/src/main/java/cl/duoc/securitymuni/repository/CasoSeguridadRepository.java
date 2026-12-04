package cl.duoc.securitymuni.repository;

import cl.duoc.securitymuni.model.CasoSeguridad;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CasoSeguridadRepository extends JpaRepository<CasoSeguridad, String> {
}
