package cl.duoc.securitymuni.dto;

public record LoginRequest(
        String credencial,
        String contrasena
) {
}
