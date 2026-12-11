package cl.duoc.dsy1105.securitymuni.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "casos_seguridad")
public class CasoEntidad {

    @Id
    @Column(length = 64)
    @JsonProperty("id")
    public String id;

    @Column(nullable = false, length = 220)
    @JsonProperty("titulo")
    public String titulo;

    @Column(nullable = false, length = 1200)
    @JsonProperty("descripcion")
    public String descripcion;

    @Column(nullable = false, length = 60)
    @JsonProperty("categoria")
    public String categoria;

    @JsonProperty("latitud")
    public Double latitud;

    @JsonProperty("longitud")
    public Double longitud;

    @Column(name = "foto_uri", length = 1024)
    @JsonProperty("fotoUri")
    public String fotoUri;

    @Column(nullable = false, length = 50)
    @JsonProperty("estado")
    public String estado = "Pendiente";

    @Column(name = "fecha_registro", length = 40)
    @JsonProperty("fechaRegistro")
    public String fechaRegistro;

    @JsonIgnore
    @Column(name = "orden_creacion")
    public Long orden = System.currentTimeMillis();

    public CasoEntidad() {
    }

    public CasoEntidad(
            String id,
            String titulo,
            String descripcion,
            String categoria,
            Double latitud,
            Double longitud,
            String fotoUri,
            String estado,
            String fechaRegistro,
            Long orden
    ) {
        this.id = id;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.latitud = latitud;
        this.longitud = longitud;
        this.fotoUri = fotoUri;
        this.estado = estado;
        this.fechaRegistro = fechaRegistro;
        this.orden = orden;
    }
}
