package ec.edu.upse.prestamos.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PeriodoTest {

    private static Periodo p(int horaInicio, int horaFin) {
        return new Periodo(LocalDateTime.of(2026, 12, 15, horaInicio, 0),
                           LocalDateTime.of(2026, 12, 15, horaFin, 0));
    }

    @Test
    void periodosQueSeCruzanSeTraslapan() {
        assertTrue(p(8, 10).seTraslapaCon(p(9, 11)));
        assertTrue(p(9, 11).seTraslapaCon(p(8, 10)));
    }

    @Test
    void periodoContenidoEnOtroSeTraslapa() {
        assertTrue(p(8, 12).seTraslapaCon(p(9, 10)));
    }

    @Test
    void periodosContiguosNoSeTraslapan() {
        assertFalse(p(8, 10).seTraslapaCon(p(10, 12)));
        assertFalse(p(10, 12).seTraslapaCon(p(8, 10)));
    }

    @Test
    void periodosSeparadosNoSeTraslapan() {
        assertFalse(p(8, 9).seTraslapaCon(p(11, 12)));
    }

    @Test
    void inicioDebeSerAnteriorAlFin() {
        assertThrows(ReglaNegocioException.class, () -> p(10, 10));
        assertThrows(ReglaNegocioException.class, () -> p(11, 10));
    }
}
