package ec.edu.upse.prestamos.domain;

import java.time.LocalDateTime;

/** Criterios opcionales (null = no filtra). Función pura: decide si una solicitud coincide. */
public record FiltroSolicitudes(EstadoSolicitud estado, Long unidadId, String solicitante,
                                LocalDateTime desde, LocalDateTime hasta) {

    public static FiltroSolicitudes ninguno() {
        return new FiltroSolicitudes(null, null, null, null, null);
    }

    public boolean coincide(Solicitud s) {
        return (estado == null || s.estado() == estado)
                && (unidadId == null || s.unidadId().equals(unidadId))
                && (solicitante == null || s.solicitante().toLowerCase().contains(solicitante.toLowerCase()))
                && (desde == null || !s.periodo().fin().isBefore(desde))
                && (hasta == null || !s.periodo().inicio().isAfter(hasta));
    }
}
