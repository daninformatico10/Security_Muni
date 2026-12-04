package cl.duoc.securitymuni.dto;

import cl.duoc.securitymuni.model.Usuario;

public record LoginResponse(
        boolean autenticado,
        String mensaje,
        Usuario usuario
) {
}
