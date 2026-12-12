package ec.edu.upse.prestamos.domain;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Objects;

/**
 * Solicitud de préstamo. Inmutable: cada transición devuelve una NUEVA solicitud.
 * El solicitante es el nombre de usuario autenticado (lo deriva el servidor, nunca el cliente).
 */
public record Solicitud(
        Long id,
        Long unidadId,
        String solicitante,
        Periodo periodo,
        EstadoSolicitud estado,
        LocalDateTime creadaEn,
        LocalDateTime entregadaEn,
        LocalDateTime devueltaEn) {

    public Solicitud {
        Objects.requireNonNull(unidadId, "La unidad es obligatoria");
        Objects.requireNonNull(periodo, "El periodo es obligatorio");
        Objects.requireNonNull(estado, "El estado es obligatorio");
        if (solicitante == null || solicitante.isBlank()) {
            throw new ReglaNegocioException("El solicitante es obligatorio");
        }
    }

    /**
     * Crea una solicitud PENDIENTE.
     * @param prestamosDelSolicitante solicitudes existentes del mismo solicitante (para la regla de bloqueo)
     */
    public static Solicitud crear(Unidad unidad, String solicitante, Periodo periodo,
                                  Collection<Solicitud> prestamosDelSolicitante, LocalDateTime ahora) {
        if (!unidad.estaOperativa()) {
            throw new ReglaNegocioException("La unidad " + unidad.codigo() + " está fuera de servicio y no se puede reservar");
        }
        boolean tieneVencidos = prestamosDelSolicitante.stream().anyMatch(s -> s.estaVencida(ahora));
        if (tieneVencidos) {
            throw new ReglaNegocioException("Tiene un préstamo entregado y vencido sin devolver; no puede crear nuevas solicitudes");
        }
        return new Solicitud(null, unidad.id(), solicitante, periodo, EstadoSolicitud.PENDIENTE, ahora, null, null);
    }

    /** @param otrasDeLaUnidad solicitudes existentes de la misma unidad */
    public Solicitud aprobar(Collection<Solicitud> otrasDeLaUnidad) {
        validarTransicion(EstadoSolicitud.APROBADA);
        boolean hayTraslape = otrasDeLaUnidad.stream()
                .filter(o -> !Objects.equals(o.id, this.id))
                .filter(o -> o.estado.ocupaUnidad())
                .anyMatch(o -> o.periodo.seTraslapaCon(this.periodo));
        if (hayTraslape) {
            throw new ReglaNegocioException("El periodo se traslapa con otra solicitud aprobada para la misma unidad");
        }
        return conEstado(EstadoSolicitud.APROBADA);
    }

    public Solicitud rechazar() {
        validarTransicion(EstadoSolicitud.RECHAZADA);
        return conEstado(EstadoSolicitud.RECHAZADA);
    }

    public Solicitud cancelar() {
        validarTransicion(EstadoSolicitud.CANCELADA);
        return conEstado(EstadoSolicitud.CANCELADA);
    }

    public Solicitud entregar(Unidad unidad, LocalDateTime ahora) {
        validarTransicion(EstadoSolicitud.ENTREGADA);
        if (!unidad.estaOperativa()) {
            throw new ReglaNegocioException("La unidad " + unidad.codigo() + " está fuera de servicio y no se puede entregar");
        }
        return new Solicitud(id, unidadId, solicitante, periodo, EstadoSolicitud.ENTREGADA, creadaEn, ahora, null);
    }

    public Solicitud devolver(LocalDateTime ahora) {
        validarTransicion(EstadoSolicitud.DEVUELTA);
        return new Solicitud(id, unidadId, solicitante, periodo, EstadoSolicitud.DEVUELTA, creadaEn, entregadaEn, ahora);
    }

    /** Entregada, con el periodo ya terminado y sin devolver. */
    public boolean estaVencida(LocalDateTime ahora) {
        return estado == EstadoSolicitud.ENTREGADA && periodo.terminoAntesDe(ahora);
    }

    public boolean perteneceA(String usuario) {
        return solicitante.equals(usuario);
    }

    public Solicitud conId(Long nuevoId) {
        return new Solicitud(nuevoId, unidadId, solicitante, periodo, estado, creadaEn, entregadaEn, devueltaEn);
    }

    private Solicitud conEstado(EstadoSolicitud nuevo) {
        return new Solicitud(id, unidadId, solicitante, periodo, nuevo, creadaEn, entregadaEn, devueltaEn);
    }

    private void validarTransicion(EstadoSolicitud destino) {
        if (!estado.puedePasarA(destino)) {
            throw new ReglaNegocioException("Transición inválida: una solicitud " + estado + " no puede pasar a " + destino);
        }
    }
}
