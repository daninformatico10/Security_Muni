package cl.duoc.dsy1105.securitymuni.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuarios")
public class UsuarioEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty("id")
    public Integer id;

    @Column(nullable = false, length = 120)
    @JsonProperty("nombre")
    public String nombre;

    @Column(nullable = false, length = 120)
    @JsonProperty("apellido")
    public String apellido = "";

    @Column(nullable = false, length = 80)
    @JsonProperty("nacionalidad")
    public String nacionalidad = "Chilena";

    @Column(nullable = false, length = 40)
    @JsonProperty("telefono")
    public String telefono = "";

    @Column(nullable = false, unique = true, length = 160)
    @JsonProperty("correo")
    public String correo;

    @JsonProperty("edad")
    public Integer edad;

    @JsonProperty(value = "password", access = JsonProperty.Access.WRITE_ONLY)
    @Column(nullable = false, length = 255)
    public String password;

    @Column(name = "acepta_terminos", nullable = false)
    @JsonProperty("aceptaTerminos")
    public boolean aceptaTerminos = true;

    @Column(name = "quiere_notificaciones", nullable = false)
    @JsonProperty("quiereNotificaciones")
    public boolean quiereNotificaciones = false;

    public UsuarioEntidad() {
    }

    public UsuarioEntidad(
            String nombre,
            String apellido,
            String nacionalidad,
            String telefono,
            String correo,
            Integer edad,
            String password,
            boolean aceptaTerminos,
            boolean quiereNotificaciones
    ) {
        this.nombre = nombre;
        this.apellido = apellido != null ? apellido : "";
        this.nacionalidad = (nacionalidad != null && !nacionalidad.isBlank()) ? nacionalidad : "Chilena";
        this.telefono = telefono != null ? telefono : "";
        this.correo = correo;
        this.edad = edad;
        this.password = password;
        this.aceptaTerminos = aceptaTerminos;
        this.quiereNotificaciones = quiereNotificaciones;
    }
}
