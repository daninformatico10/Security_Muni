package cl.duoc.securitymuni.repository;

import cl.duoc.securitymuni.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    Optional<Usuario> findByCorreoIgnoreCase(String correo);
    Optional<Usuario> findByNombreIgnoreCase(String nombre);
    boolean existsByCorreoIgnoreCase(String correo);
}
