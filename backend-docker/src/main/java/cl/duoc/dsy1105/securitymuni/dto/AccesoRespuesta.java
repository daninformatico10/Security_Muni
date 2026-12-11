package cl.duoc.dsy1105.securitymuni.dto;

import cl.duoc.dsy1105.securitymuni.entity.UsuarioEntidad;

public record AccesoRespuesta(boolean autenticado, String mensaje, UsuarioEntidad usuario) {
}
