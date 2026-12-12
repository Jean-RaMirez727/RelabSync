package ec.edu.upse.prestamos.application;

import ec.edu.upse.prestamos.domain.*;
import ec.edu.upse.prestamos.fakes.SolicitudRepositoryEnMemoria;
import ec.edu.upse.prestamos.fakes.UnidadRepositoryEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.*;

import static org.junit.jupiter.api.Assertions.*;

/** Casos de uso con repositorios en memoria: datos solo durante el test, sin PostgreSQL. */
class SolicitudServiceTest {

    private static final Instant HOY = LocalDateTime.of(2026, 12, 10, 12, 0).toInstant(ZoneOffset.UTC);

    private SolicitudRepositoryEnMemoria solicitudes;
    private UnidadRepositoryEnMemoria unidades;
    private SolicitudService service;
    private CatalogoService catalogo;
    private Unidad laptop;

    @BeforeEach
    void preparar() {
        solicitudes = new SolicitudRepositoryEnMemoria();
        unidades = new UnidadRepositoryEnMemoria();
        service = new SolicitudService(solicitudes, unidades, Clock.fixed(HOY, ZoneOffset.UTC));
        catalogo = new CatalogoService(unidades, solicitudes);
        laptop = catalogo.registrar("LAP-001", "Laptop Dell", "Laptop");
    }

    private static Periodo dia(int d) {
        return new Periodo(LocalDateTime.of(2026, 12, d, 8, 0), LocalDateTime.of(2026, 12, d, 18, 0));
    }

    @Test
    void cicloCompletoReservaAprobacionEntregaDevolucion() {
        Solicitud s = service.crear("ana", laptop.id(), dia(15));
        service.aprobar(s.id());
        service.entregar(s.id());
        Solicitud fin = service.devolver(s.id());

        assertEquals(EstadoSolicitud.DEVUELTA, fin.estado());
        assertEquals(EstadoSolicitud.DEVUELTA, solicitudes.buscarPorId(s.id()).orElseThrow().estado());
    }

    @Test
    void segundaAprobacionTraslapadaParaLaMismaUnidadFalla() {
        Solicitud a = service.crear("ana", laptop.id(), dia(15));
        Solicitud b = service.crear("luis", laptop.id(), dia(15));
        service.aprobar(a.id());
        assertThrows(ReglaNegocioException.class, () -> service.aprobar(b.id()));
    }

    @Test
    void unSolicitanteNoVeNiCancelaSolicitudesAjenas() {
        Solicitud deAna = service.crear("ana", laptop.id(), dia(15));
        assertThrows(RecursoNoEncontradoException.class, () -> service.obtenerPropia(deAna.id(), "luis"));
        assertThrows(RecursoNoEncontradoException.class, () -> service.cancelarPropia(deAna.id(), "luis"));
        assertEquals(EstadoSolicitud.CANCELADA, service.cancelarPropia(deAna.id(), "ana").estado());
    }

    @Test
    void listarPropiasSoloDevuelveLasDelUsuario() {
        service.crear("ana", laptop.id(), dia(15));
        service.crear("luis", laptop.id(), dia(16));
        assertEquals(1, service.listarPropias("ana", FiltroSolicitudes.ninguno()).size());
        assertEquals(2, service.listarTodas(FiltroSolicitudes.ninguno()).size());
    }

    @Test
    void filtrarPorEstado() {
        Solicitud a = service.crear("ana", laptop.id(), dia(15));
        service.crear("luis", laptop.id(), dia(16));
        service.aprobar(a.id());
        var filtro = new FiltroSolicitudes(EstadoSolicitud.APROBADA, null, null, null, null);
        assertEquals(1, service.listarTodas(filtro).size());
    }

    @Test
    void prestamoVencidoBloqueaAlSolicitante() {
        Solicitud vieja = service.crear("ana", laptop.id(), dia(5)); // periodo ya pasado
        service.aprobar(vieja.id());
        service.entregar(vieja.id()); // entregada y nunca devuelta
        assertThrows(ReglaNegocioException.class, () -> service.crear("ana", laptop.id(), dia(20)));
        assertDoesNotThrow(() -> service.crear("luis", laptop.id(), dia(20)));
    }

    @Test
    void unidadFueraDeServicioNoSeReservaNiEntrega() {
        Solicitud s = service.crear("ana", laptop.id(), dia(15));
        service.aprobar(s.id());
        catalogo.cambiarEstado(laptop.id(), EstadoUnidad.FUERA_DE_SERVICIO);
        assertThrows(ReglaNegocioException.class, () -> service.entregar(s.id()));
        assertThrows(ReglaNegocioException.class, () -> service.crear("luis", laptop.id(), dia(20)));
    }

    @Test
    void disponibilidadConsideraAprobadasYEstado() {
        Solicitud s = service.crear("ana", laptop.id(), dia(15));
        assertTrue(catalogo.estaDisponible(laptop.id(), dia(15)));
        service.aprobar(s.id());
        assertFalse(catalogo.estaDisponible(laptop.id(), dia(15)));
        assertTrue(catalogo.estaDisponible(laptop.id(), dia(16)));
    }

    @Test
    void codigoDeUnidadDuplicadoFalla() {
        assertThrows(ReglaNegocioException.class, () -> catalogo.registrar("LAP-001", "Otra", "Laptop"));
    }

    @Test
    void solicitudInexistenteDa404() {
        assertThrows(RecursoNoEncontradoException.class, () -> service.aprobar(999L));
    }
}
