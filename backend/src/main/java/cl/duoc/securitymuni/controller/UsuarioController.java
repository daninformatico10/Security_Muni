package cl.duoc.securitymuni.controller;

import cl.duoc.securitymuni.dto.LoginRequest;
import cl.duoc.securitymuni.dto.LoginResponse;
import cl.duoc.securitymuni.model.Usuario;
import cl.duoc.securitymuni.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

/**
 * Controlador REST de cuentas vecinales e inspectores de San Joaquín (`/api/usuarios`).
 */
@RestController
@RequestMapping("/api/usuarios")
@CrossOrigin(origins = "*")
public class UsuarioController {

    private final UsuarioRepository usuarioRepo;
    private final PasswordEncoder codificadorClave;

    public UsuarioController(UsuarioRepository usuarioRepo, PasswordEncoder codificadorClave) {
        this.usuarioRepo = usuarioRepo;
        this.codificadorClave = codificadorClave;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Usuario inscribirVecinoSanJoaquin(@RequestBody Usuario entrante) {
        if (entrante.getCorreo() == null || entrante.getCorreo().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Correo obligatorio");
        }
        String correoNormalizado = entrante.getCorreo().trim();
        if (usuarioRepo.existsByCorreoIgnoreCase(correoNormalizado)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Correo ya inscrito en San Joaquín");
        }
        if (entrante.getPassword() == null || entrante.getPassword().trim().length() < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contraseña inválida");
        }
        entrante.setId(null);
        entrante.setCorreo(correoNormalizado);
        entrante.setPassword(codificadorClave.encode(entrante.getPassword().trim()));
        return usuarioRepo.save(entrante);
    }

    @PostMapping("/login")
    public LoginResponse autenticarVecinoOInspector(@RequestBody LoginRequest solicitud) {
        if (solicitud == null || solicitud.credencial() == null || solicitud.contrasena() == null) {
            return new LoginResponse(false, "Datos incompletos", null);
        }
        String idAcceso = solicitud.credencial().trim();
        String clave = solicitud.contrasena().trim();

        Optional<Usuario> cuenta = usuarioRepo.findByCorreoIgnoreCase(idAcceso)
                .or(() -> usuarioRepo.findByNombreIgnoreCase(idAcceso));

        if (cuenta.isPresent() && codificadorClave.matches(clave, cuenta.get().getPassword())) {
            return new LoginResponse(true, "Acceso autorizado en Security Muni", cuenta.get());
        }
        return new LoginResponse(false, "Credenciales no válidas", null);
    }
}
