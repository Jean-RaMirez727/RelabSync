package ec.edu.upse.prestamos.application;

import ec.edu.upse.prestamos.domain.FiltroSolicitudes;
import ec.edu.upse.prestamos.domain.Periodo;
import ec.edu.upse.prestamos.domain.Solicitud;
import ec.edu.upse.prestamos.domain.Unidad;
import ec.edu.upse.prestamos.ports.out.SolicitudRepository;
import ec.edu.upse.prestamos.ports.out.UnidadRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Casos de uso de solicitudes. "usuario" SIEMPRE es el usuario autenticado que entrega la capa web
 * (nunca un id enviado por el cliente). Las transacciones las pone el adaptador.
 */
public class SolicitudService {

    private final SolicitudRepository solicitudes;
    private final UnidadRepository unidades;
    private final Clock reloj;

    public SolicitudService(SolicitudRepository solicitudes, UnidadRepository unidades, Clock reloj) {
        this.solicitudes = solicitudes;
        this.unidades = unidades;
        this.reloj = reloj;
    }

    // ---------- SOLICITANTE ----------

    public Solicitud crear(String usuario, Long unidadId, Periodo periodo) {
        Unidad unidad = unidad(unidadId);
        List<Solicitud> propias = solicitudes.listarPorSolicitante(usuario);
        return solicitudes.guardar(Solicitud.crear(unidad, usuario, periodo, propias, ahora()));
    }

    public Solicitud cancelarPropia(Long id, String usuario) {
        return solicitudes.guardar(propia(id, usuario).cancelar());
    }

    public Solicitud obtenerPropia(Long id, String usuario) {
        return propia(id, usuario);
    }

    public List<Solicitud> listarPropias(String usuario, FiltroSolicitudes filtro) {
        return solicitudes.listarPorSolicitante(usuario).stream().filter(filtro::coincide).toList();
    }

    // ---------- LABORATORISTA ----------

    public List<Solicitud> listarTodas(FiltroSolicitudes filtro) {
        return solicitudes.listar().stream().filter(filtro::coincide).toList();
    }

    public Solicitud obtener(Long id) {
        return solicitud(id);
    }

    public Solicitud aprobar(Long id) {
        Solicitud s = solicitud(id);
        return solicitudes.guardar(s.aprobar(solicitudes.listarPorUnidad(s.unidadId())));
    }

    public Solicitud rechazar(Long id) {
        return solicitudes.guardar(solicitud(id).rechazar());
    }

    public Solicitud entregar(Long id) {
        Solicitud s = solicitud(id);
        return solicitudes.guardar(s.entregar(unidad(s.unidadId()), ahora()));
    }

    public Solicitud devolver(Long id) {
        return solicitudes.guardar(solicitud(id).devolver(ahora()));
    }

    // ---------- auxiliares ----------

    private Solicitud propia(Long id, String usuario) {
        Solicitud s = solicitud(id);
        if (!s.perteneceA(usuario)) {
            // Se responde igual que si no existiera: no se revela que la solicitud de otro existe.
            throw new RecursoNoEncontradoException("Solicitud " + id + " no encontrada");
        }
        return s;
    }

    private Solicitud solicitud(Long id) {
        return solicitudes.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Solicitud " + id + " no encontrada"));
    }

    private Unidad unidad(Long id) {
        return unidades.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Unidad " + id + " no encontrada"));
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }
}
