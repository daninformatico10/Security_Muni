package cl.duoc.securitymuni.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA que mapea la tabla `casos_seguridad` en MySQL.
 */
@Entity
@Table(name = "casos_seguridad")
public class CasoSeguridad {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(nullable = false, length = 50)
    private String categoria;

    private Double latitud;

    private Double longitud;

    @Column(name = "foto_uri", length = 1024)
    private String fotoUri;

    @Column(nullable = false, length = 50)
    private String estado = "Pendiente";

    public CasoSeguridad() {
    }

    public CasoSeguridad(
            String id,
            String titulo,
            String descripcion,
            String categoria,
            Double latitud,
            Double longitud,
            String fotoUri,
            String estado
    ) {
        this.id = id;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.latitud = latitud;
        this.longitud = longitud;
        this.fotoUri = fotoUri;
        this.estado = (estado != null && !estado.isBlank()) ? estado : "Pendiente";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public Double getLatitud() {
        return latitud;
    }

    public void setLatitud(Double latitud) {
        this.latitud = latitud;
    }

    public Double getLongitud() {
        return longitud;
    }

    public void setLongitud(Double longitud) {
        this.longitud = longitud;
    }

    public String getFotoUri() {
        return fotoUri;
    }

    public void setFotoUri(String fotoUri) {
        this.fotoUri = fotoUri;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = (estado != null && !estado.isBlank()) ? estado : "Pendiente";
    }
}
