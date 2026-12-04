package cl.duoc.securitymuni.controller;

import cl.duoc.securitymuni.model.CasoSeguridad;
import cl.duoc.securitymuni.repository.CasoSeguridadRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * Controlador REST comunal de San Joaquín para reportes en `/api/casos`.
 */
@RestController
@RequestMapping("/api/casos")
@CrossOrigin(origins = "*")
public class CasoController {

    private final CasoSeguridadRepository casoRepo;

    public CasoController(CasoSeguridadRepository casoRepo) {
        this.casoRepo = casoRepo;
    }

    @GetMapping
    public List<CasoSeguridad> listarReportesSanJoaquin() {
        return casoRepo.findAll();
    }

    @GetMapping("/{id}")
    public CasoSeguridad buscarReportePorCodigo(@PathVariable String id) {
        return casoRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Caso comunal no hallado: " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CasoSeguridad registrarIncidenteComunal(@RequestBody CasoSeguridad incidente) {
        if (incidente.getId() == null || incidente.getId().isBlank()) {
            incidente.setId("CASO-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase());
        }
        if (incidente.getEstado() == null || incidente.getEstado().isBlank()) {
            incidente.setEstado("Pendiente");
        }
        return casoRepo.save(incidente);
    }

    @PutMapping("/{id}")
    public CasoSeguridad modificarIncidenteComunal(@PathVariable String id, @RequestBody CasoSeguridad datos) {
        CasoSeguridad objetivo = casoRepo.findById(id).orElseGet(() -> {
            CasoSeguridad nuevo = new CasoSeguridad();
            nuevo.setId(id);
            return nuevo;
        });
        objetivo.setTitulo(datos.getTitulo());
        objetivo.setDescripcion(datos.getDescripcion());
        objetivo.setCategoria(datos.getCategoria());
        objetivo.setLatitud(datos.getLatitud());
        objetivo.setLongitud(datos.getLongitud());
        objetivo.setFotoUri(datos.getFotoUri());
        objetivo.setEstado(datos.getEstado());
        return casoRepo.save(objetivo);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> borrarIncidenteComunal(@PathVariable String id) {
        if (casoRepo.existsById(id)) {
            casoRepo.deleteById(id);
        }
        return ResponseEntity.noContent().build();
    }
}
