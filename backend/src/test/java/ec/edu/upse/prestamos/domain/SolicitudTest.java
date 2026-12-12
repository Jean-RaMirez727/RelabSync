package ec.edu.upse.prestamos.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas del núcleo: sin framework, sin mocks, sin base de datos. */
class SolicitudTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 10, 12, 0);
    private static final Unidad LAPTOP = new Unidad(1L, "LAP-001", "Laptop Dell", "Laptop", EstadoUnidad.OPERATIVA);

    private static Periodo dia(int dia) {
        return new Periodo(LocalDateTime.of(2026, 12, dia, 8, 0), LocalDateTime.of(2026, 12, dia, 18, 0));
    }

    private static Solicitud con(long id, EstadoSolicitud estado, Periodo periodo) {
        return new Solicitud(id, 1L, "ana", periodo, estado, AHORA, null, null);
    }

    // ---- creación ----

    @Test
    void crearDejaLaSolicitudPendiente() {
        Solicitud s = Solicitud.crear(LAPTOP, "ana", dia(15), List.of(), AHORA);
        assertEquals(EstadoSolicitud.PENDIENTE, s.estado());
        assertEquals("ana", s.solicitante());
    }

    @Test
    void noSePuedeReservarUnidadFueraDeServicio() {
        Unidad rota = LAPTOP.conEstado(EstadoUnidad.FUERA_DE_SERVICIO);
        assertThrows(ReglaNegocioException.class, () -> Solicitud.crear(rota, "ana", dia(15), List.of(), AHORA));
    }

    @Test
    void prestamoEntregadoVencidoBloqueaNuevasSolicitudes() {
        Solicitud vencida = con(9, EstadoSolicitud.ENTREGADA, dia(5)); // terminó el 5, hoy es 10
        var ex = assertThrows(ReglaNegocioException.class,
                () -> Solicitud.crear(LAPTOP, "ana", dia(15), List.of(vencida), AHORA));
        assertTrue(ex.getMessage().contains("vencido"));
    }

    @Test
    void prestamoEntregadoNoVencidoNoBloquea() {
        Solicitud enCurso = con(9, EstadoSolicitud.ENTREGADA, new Periodo(AHORA.minusHours(2), AHORA.plusHours(2)));
        assertDoesNotThrow(() -> Solicitud.crear(LAPTOP, "ana", dia(15), List.of(enCurso), AHORA));
    }

    @Test
    void prestamoDevueltoNoBloquea() {
        Solicitud devuelta = con(9, EstadoSolicitud.DEVUELTA, dia(5));
        assertDoesNotThrow(() -> Solicitud.crear(LAPTOP, "ana", dia(15), List.of(devuelta), AHORA));
    }

    // ---- aprobación y traslape ----

    @Test
    void noSeApruebaSiSeTraslapaConOtraAprobada() {
        Solicitud aprobada = con(1, EstadoSolicitud.APROBADA, dia(15));
        Solicitud nueva = con(2, EstadoSolicitud.PENDIENTE, dia(15));
        assertThrows(ReglaNegocioException.class, () -> nueva.aprobar(List.of(aprobada, nueva)));
    }

    @Test
    void seApruebaSiLaOtraEstaSoloPendiente() {
        Solicitud pendiente = con(1, EstadoSolicitud.PENDIENTE, dia(15));
        Solicitud nueva = con(2, EstadoSolicitud.PENDIENTE, dia(15));
        assertEquals(EstadoSolicitud.APROBADA, nueva.aprobar(List.of(pendiente, nueva)).estado());
    }

    @Test
    void periodosContiguosSiSePuedenAprobar() {
        Periodo manana = new Periodo(LocalDateTime.of(2026, 12, 15, 8, 0), LocalDateTime.of(2026, 12, 15, 10, 0));
        Periodo siguiente = new Periodo(LocalDateTime.of(2026, 12, 15, 10, 0), LocalDateTime.of(2026, 12, 15, 12, 0));
        Solicitud aprobada = con(1, EstadoSolicitud.APROBADA, manana);
        Solicitud nueva = con(2, EstadoSolicitud.PENDIENTE, siguiente);
        assertEquals(EstadoSolicitud.APROBADA, nueva.aprobar(List.of(aprobada)).estado());
    }

    // ---- transiciones ----

    @Test
    void cicloCompletoValido() {
        Solicitud s = con(1, EstadoSolicitud.PENDIENTE, dia(15))
                .aprobar(List.of())
                .entregar(LAPTOP, AHORA)
                .devolver(AHORA.plusDays(1));
        assertEquals(EstadoSolicitud.DEVUELTA, s.estado());
        assertNotNull(s.entregadaEn());
        assertNotNull(s.devueltaEn());
    }

    @Test
    void aprobadaPuedeCancelarseAntesDeLaEntrega() {
        assertEquals(EstadoSolicitud.CANCELADA, con(1, EstadoSolicitud.APROBADA, dia(15)).cancelar().estado());
    }

    @Test
    void entregadaNoPuedeCancelarse() {
        assertThrows(ReglaNegocioException.class, () -> con(1, EstadoSolicitud.ENTREGADA, dia(15)).cancelar());
    }

    @Test
    void soloUnaEntregadaPuedeDevolverse() {
        assertThrows(ReglaNegocioException.class, () -> con(1, EstadoSolicitud.APROBADA, dia(15)).devolver(AHORA));
        assertThrows(ReglaNegocioException.class, () -> con(1, EstadoSolicitud.PENDIENTE, dia(15)).devolver(AHORA));
    }

    @Test
    void pendienteNoPuedeEntregarseDirectamente() {
        assertThrows(ReglaNegocioException.class, () -> con(1, EstadoSolicitud.PENDIENTE, dia(15)).entregar(LAPTOP, AHORA));
    }

    @Test
    void rechazadaEsEstadoFinal() {
        Solicitud rechazada = con(1, EstadoSolicitud.PENDIENTE, dia(15)).rechazar();
        assertThrows(ReglaNegocioException.class, () -> rechazada.aprobar(List.of()));
        assertThrows(ReglaNegocioException.class, rechazada::cancelar);
    }

    @Test
    void unidadFueraDeServicioNoSePuedeEntregar() {
        Unidad rota = LAPTOP.conEstado(EstadoUnidad.FUERA_DE_SERVICIO);
        assertThrows(ReglaNegocioException.class, () -> con(1, EstadoSolicitud.APROBADA, dia(15)).entregar(rota, AHORA));
    }

    @Test
    void elMensajeDeTransicionInvalidaEsClaro() {
        var ex = assertThrows(ReglaNegocioException.class, () -> con(1, EstadoSolicitud.DEVUELTA, dia(15)).cancelar());
        assertEquals("Transición inválida: una solicitud DEVUELTA no puede pasar a CANCELADA", ex.getMessage());
    }
}
