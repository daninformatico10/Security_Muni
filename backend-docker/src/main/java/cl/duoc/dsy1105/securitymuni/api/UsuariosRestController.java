package cl.duoc.dsy1105.securitymuni.api;

import cl.duoc.dsy1105.securitymuni.dto.AccesoPeticion;
import cl.duoc.dsy1105.securitymuni.dto.AccesoRespuesta;
import cl.duoc.dsy1105.securitymuni.entity.UsuarioEntidad;
import cl.duoc.dsy1105.securitymuni.repo.UsuarioJpaRepo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "2. Usuarios y Autenticacion (BCrypt)", description = "Registro e inicio de sesion cifrado contra PostgreSQL")
public class UsuariosRestController {

    private final UsuarioJpaRepo repo;
    private final PasswordEncoder bcrypt;

    public UsuariosRestController(UsuarioJpaRepo repo, PasswordEncoder bcrypt) {
        this.repo = repo;
        this.bcrypt = bcrypt;
    }

    @GetMapping
    @Operation(summary = "Listar usuarios registrados (sin exponer contrasenas)")
    public List<UsuarioEntidad> listarUsuarios() {
        return repo.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar nuevo usuario con contrasena cifrada BCrypt")
    public UsuarioEntidad registrar(@RequestBody UsuarioEntidad nuevo) {
        if (nuevo.correo == null || nuevo.correo.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El correo es obligatorio");
        }
        String correoLimpio = nuevo.correo.trim();
        if (repo.existsByCorreoIgnoreCase(correoLimpio)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya esta registrado");
        }
        if (nuevo.password == null || nuevo.password.trim().length() < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contrasena demasiado corta");
        }
        nuevo.id = null;
        nuevo.correo = correoLimpio;
        nuevo.password = bcrypt.encode(nuevo.password.trim());
        return repo.save(nuevo);
    }

    @PostMapping("/login")
    @Operation(summary = "Autenticar usuario validando hash BCrypt")
    public AccesoRespuesta login(@RequestBody AccesoPeticion req) {
        if (req == null || req.credencial() == null || req.contrasena() == null) {
            return new AccesoRespuesta(false, "Credenciales incompletas", null);
        }
        String cred = req.credencial().trim();
        String pass = req.contrasena().trim();

        Optional<UsuarioEntidad> encontrado = repo.findByCorreoIgnoreCase(cred)
                .or(() -> repo.findByNombreIgnoreCase(cred));

        if (encontrado.isPresent() && bcrypt.matches(pass, encontrado.get().password)) {
            return new AccesoRespuesta(true, "Sesion iniciada en servidor externo", encontrado.get());
        }
        return new AccesoRespuesta(false, "Credenciales invalidas", null);
    }
}
