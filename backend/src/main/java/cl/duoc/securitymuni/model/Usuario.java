package cl.duoc.securitymuni.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA que mapea la tabla `usuarios` en MySQL.
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 120)
    private String apellido = "";

    @Column(nullable = false, length = 80)
    private String nacionalidad = "Chilena";

    @Column(nullable = false, length = 40)
    private String telefono = "";

    @Column(nullable = false, unique = true, length = 160)
    private String correo;

    private Integer edad;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(nullable = false, length = 255)
    private String password;

    @Column(name = "acepta_terminos", nullable = false)
    private boolean aceptaTerminos = true;

    @Column(name = "quiere_notificaciones", nullable = false)
    private boolean quiereNotificaciones = false;

    public Usuario() {
    }

    public Usuario(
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

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido != null ? apellido : "";
    }

    public String getNacionalidad() {
        return nacionalidad;
    }

    public void setNacionalidad(String nacionalidad) {
        this.nacionalidad = (nacionalidad != null && !nacionalidad.isBlank()) ? nacionalidad : "Chilena";
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono != null ? telefono : "";
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public Integer getEdad() {
        return edad;
    }

    public void setEdad(Integer edad) {
        this.edad = edad;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public boolean isAceptaTerminos() {
        return aceptaTerminos;
    }

    public void setAceptaTerminos(boolean aceptaTerminos) {
        this.aceptaTerminos = aceptaTerminos;
    }

    public boolean isQuiereNotificaciones() {
        return quiereNotificaciones;
    }

    public void setQuiereNotificaciones(boolean quiereNotificaciones) {
        this.quiereNotificaciones = quiereNotificaciones;
    }
}
