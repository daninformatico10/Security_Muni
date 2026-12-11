package cl.duoc.dsy1105.securitymuni.repo;

import cl.duoc.dsy1105.securitymuni.entity.UsuarioEntidad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioJpaRepo extends JpaRepository<UsuarioEntidad, Integer> {
    Optional<UsuarioEntidad> findByCorreoIgnoreCase(String correo);
    Optional<UsuarioEntidad> findByNombreIgnoreCase(String nombre);
    boolean existsByCorreoIgnoreCase(String correo);
}
