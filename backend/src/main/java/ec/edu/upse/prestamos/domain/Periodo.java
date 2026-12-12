package ec.edu.upse.prestamos.domain;

import java.time.LocalDateTime;
import java.util.Objects;

/** Intervalo semiabierto [inicio, fin): un periodo que termina cuando otro empieza NO se traslapa. */
public record Periodo(LocalDateTime inicio, LocalDateTime fin) {

    public Periodo {
        Objects.requireNonNull(inicio, "El inicio es obligatorio");
        Objects.requireNonNull(fin, "El fin es obligatorio");
        if (!inicio.isBefore(fin)) {
            throw new ReglaNegocioException("El inicio del periodo debe ser anterior al fin");
        }
    }

    public boolean seTraslapaCon(Periodo otro) {
        return this.inicio.isBefore(otro.fin) && otro.inicio.isBefore(this.fin);
    }

    public boolean terminoAntesDe(LocalDateTime momento) {
        return fin.isBefore(momento);
    }
}
