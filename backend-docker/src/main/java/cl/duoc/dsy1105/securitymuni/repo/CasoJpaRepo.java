package cl.duoc.dsy1105.securitymuni.repo;

import cl.duoc.dsy1105.securitymuni.entity.CasoEntidad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CasoJpaRepo extends JpaRepository<CasoEntidad, String> {
    List<CasoEntidad> findAllByOrderByOrdenDesc();
}
