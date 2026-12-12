package ec.edu.upse.prestamos.adapters.in.web;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ec.edu.upse.prestamos.application.CatalogoService;
import ec.edu.upse.prestamos.domain.EstadoUnidad;
import ec.edu.upse.prestamos.domain.Periodo;
import ec.edu.upse.prestamos.domain.Unidad;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/unidades")
public class CatalogoController {

    private final CatalogoService service;

    public CatalogoController(CatalogoService service) {
        this.service = service;
    }

    // DTO para registrar o actualizar
    public record UnidadRequest(@NotBlank String codigo, 
                                @NotBlank String nombre, 
                                String categoria) {}

    // DTO para cambiar el estado: {"estado": "FUERA_DE_SERVICIO"}
    public record CambioEstadoRequest(@NotNull EstadoUnidad estado) {}

    // ==========================================
    // ENDPOINTS PARA AMBOS PERFILES (Logueados)
    // ==========================================

    @GetMapping
    public List<Unidad> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public Unidad obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @GetMapping("/{id}/disponible")
    public boolean estaDisponible(@PathVariable Long id,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        return service.estaDisponible(id, new Periodo(inicio, fin));
    }

    // ==========================================
    // ENDPOINTS SOLO PARA LABORATORISTA
    // ==========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('LABORATORISTA')")
    @Transactional
    public Unidad registrar(@Valid @RequestBody UnidadRequest req) {
        return service.registrar(req.codigo(), req.nombre(), req.categoria());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('LABORATORISTA')")
    @Transactional
    public Unidad actualizar(@PathVariable Long id, @Valid @RequestBody UnidadRequest req) {
        return service.actualizar(id, req.codigo(), req.nombre(), req.categoria());
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('LABORATORISTA')")
    @Transactional
    public Unidad cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoRequest req) {
        return service.cambiarEstado(id, req.estado());
    }
}