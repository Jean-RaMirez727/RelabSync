package ec.edu.upse.prestamos.domain;

import java.util.Map;
import java.util.Set;

public enum EstadoSolicitud {
    PENDIENTE, APROBADA, RECHAZADA, CANCELADA, ENTREGADA, DEVUELTA;

    /** Tabla de transiciones permitidas: estado actual -> estados destino válidos. */
    private static final Map<EstadoSolicitud, Set<EstadoSolicitud>> TRANSICIONES = Map.of(
            PENDIENTE, Set.of(APROBADA, RECHAZADA, CANCELADA),
            APROBADA, Set.of(CANCELADA, ENTREGADA),
            ENTREGADA, Set.of(DEVUELTA),
            RECHAZADA, Set.of(),
            CANCELADA, Set.of(),
            DEVUELTA, Set.of()
    );

    public boolean puedePasarA(EstadoSolicitud destino) {
        return TRANSICIONES.get(this).contains(destino);
    }

    /** Estados que ocupan la unidad en su periodo. */
    public boolean ocupaUnidad() {
        return this == APROBADA || this == ENTREGADA;
    }
}
