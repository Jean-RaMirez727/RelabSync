package ec.edu.upse.prestamos.adapters.in.web;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ec.edu.upse.prestamos.application.SolicitudService;
import ec.edu.upse.prestamos.domain.EstadoSolicitud;
import ec.edu.upse.prestamos.domain.FiltroSolicitudes;
import ec.edu.upse.prestamos.domain.Periodo;
import ec.edu.upse.prestamos.domain.Solicitud;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudController {

    private final SolicitudService service;

    public SolicitudController(SolicitudService service) {
        this.service = service;
    }

    // DTO para recibir los datos de creación
    public record CrearSolicitudRequest(@NotNull Long unidadId, @NotNull Periodo periodo) {}

    // ==========================================
    // ENDPOINTS PARA SOLICITANTE
    // ==========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SOLICITANTE')")
    @Transactional
    public Solicitud crear(@AuthenticationPrincipal UserDetails user,
                           @Valid @RequestBody CrearSolicitudRequest req) {
        // El usuario sale SIEMPRE de la sesión (user.getUsername())
        return service.crear(user.getUsername(), req.unidadId(), req.periodo());
    }

    @GetMapping("/mias")
    @PreAuthorize("hasRole('SOLICITANTE')")
    public List<Solicitud> listarPropias(@AuthenticationPrincipal UserDetails user,
                                         @RequestParam(required = false) EstadoSolicitud estado,
                                         @RequestParam(required = false) Long unidadId,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta) {
        // Para el solicitante, ignoramos el filtro "solicitante" por seguridad
        FiltroSolicitudes filtro = new FiltroSolicitudes(estado, unidadId, null, desde, hasta);
        return service.listarPropias(user.getUsername(), filtro);
    }

    @GetMapping("/mias/{id}")
    @PreAuthorize("hasRole('SOLICITANTE')")
    public Solicitud obtenerPropia(@AuthenticationPrincipal UserDetails user, @PathVariable Long id) {
        return service.obtenerPropia(id, user.getUsername());
    }

    @PostMapping("/mias/{id}/cancelar")
    @PreAuthorize("hasRole('SOLICITANTE')")
    @Transactional
    public Solicitud cancelarPropia(@AuthenticationPrincipal UserDetails user, @PathVariable Long id) {
        return service.cancelarPropia(id, user.getUsername());
    }

    // ==========================================
    // ENDPOINTS PARA LABORATORISTA
    // ==========================================

    @GetMapping
    @PreAuthorize("hasRole('LABORATORISTA')")
    public List<Solicitud> listarTodas(@RequestParam(required = false) EstadoSolicitud estado,
                                       @RequestParam(required = false) Long unidadId,
                                       @RequestParam(required = false) String solicitante,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta) {
        return service.listarTodas(new FiltroSolicitudes(estado, unidadId, solicitante, desde, hasta));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('LABORATORISTA')")
    public Solicitud obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping("/{id}/aprobar")
    @PreAuthorize("hasRole('LABORATORISTA')")
    @Transactional
    public Solicitud aprobar(@PathVariable Long id) {
        return service.aprobar(id);
    }

    @PostMapping("/{id}/rechazar")
    @PreAuthorize("hasRole('LABORATORISTA')")
    @Transactional
    public Solicitud rechazar(@PathVariable Long id) {
        return service.rechazar(id);
    }

    @PostMapping("/{id}/entregar")
    @PreAuthorize("hasRole('LABORATORISTA')")
    @Transactional
    public Solicitud entregar(@PathVariable Long id) {
        return service.entregar(id);
    }

    @PostMapping("/{id}/devolver")
    @PreAuthorize("hasRole('LABORATORISTA')")
    @Transactional
    public Solicitud devolver(@PathVariable Long id) {
        return service.devolver(id);
    }
}