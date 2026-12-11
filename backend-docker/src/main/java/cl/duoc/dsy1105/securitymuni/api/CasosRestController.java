package cl.duoc.dsy1105.securitymuni.api;

import cl.duoc.dsy1105.securitymuni.entity.CasoEntidad;
import cl.duoc.dsy1105.securitymuni.repo.CasoJpaRepo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/casos")
@Tag(name = "1. Casos de Seguridad (CRUD)", description = "Operaciones CRUD persistidas en PostgreSQL externo en Docker")
public class CasosRestController {

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final CasoJpaRepo repo;

    public CasosRestController(CasoJpaRepo repo) {
        this.repo = repo;
    }

    private String ahoraChile() {
        return ZonedDateTime.now(ZoneId.of("America/Santiago")).format(FMT_FECHA);
    }

    @GetMapping
    @Operation(summary = "Listar todos los casos de seguridad", description = "Retorna la lista actualizada de reportes almacenados en PostgreSQL ordenados del mas reciente al mas antiguo.")
    public List<CasoEntidad> listarCasos() {
        return repo.findAllByOrderByOrdenDesc();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener detalle de un caso por ID")
    public CasoEntidad detallePorId(@PathVariable String id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Caso no encontrado: " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear un nuevo caso de seguridad", description = "Guarda un nuevo reporte vecinal o de patrullaje en la base de datos externa.")
    public CasoEntidad crearNuevoCaso(@RequestBody CasoEntidad cuerpo) {
        if (cuerpo.id == null || cuerpo.id.isBlank()) {
            cuerpo.id = "CASO-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        }
        if (cuerpo.estado == null || cuerpo.estado.isBlank()) {
            cuerpo.estado = "Pendiente";
        }
        if (cuerpo.fechaRegistro == null || cuerpo.fechaRegistro.isBlank()) {
            cuerpo.fechaRegistro = ahoraChile();
        }
        cuerpo.orden = System.currentTimeMillis();
        return repo.save(cuerpo);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar o editar un caso completo (PUT)", description = "Modifica titulo, descripcion, categoria, coordenadas, evidencia o estado en PostgreSQL.")
    public CasoEntidad editarCaso(@PathVariable String id, @RequestBody CasoEntidad datos) {
        CasoEntidad actual = repo.findById(id).orElseGet(() -> {
            CasoEntidad nuevo = new CasoEntidad();
            nuevo.id = id;
            nuevo.fechaRegistro = ahoraChile();
            nuevo.orden = System.currentTimeMillis();
            return nuevo;
        });
        if (datos.titulo != null) actual.titulo = datos.titulo;
        if (datos.descripcion != null) actual.descripcion = datos.descripcion;
        if (datos.categoria != null) actual.categoria = datos.categoria;
        if (datos.latitud != null) actual.latitud = datos.latitud;
        if (datos.longitud != null) actual.longitud = datos.longitud;
        if (datos.fotoUri != null) actual.fotoUri = datos.fotoUri;
        if (datos.estado != null && !datos.estado.isBlank()) actual.estado = datos.estado;
        if (actual.fechaRegistro == null || actual.fechaRegistro.isBlank()) {
            actual.fechaRegistro = (datos.fechaRegistro != null && !datos.fechaRegistro.isBlank())
                    ? datos.fechaRegistro
                    : ahoraChile();
        }
        return repo.save(actual);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Actualizar parcialmente estado o campos de un caso (PATCH)")
    public CasoEntidad parchearCaso(@PathVariable String id, @RequestBody CasoEntidad parcial) {
        return editarCaso(id, parcial);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un caso de seguridad de la base de datos")
    public ResponseEntity<Void> eliminarCaso(@PathVariable String id) {
        if (repo.existsById(id)) {
            repo.deleteById(id);
        }
        return ResponseEntity.noContent().build();
    }
}
