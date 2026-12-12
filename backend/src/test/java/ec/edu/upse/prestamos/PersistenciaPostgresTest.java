package ec.edu.upse.prestamos;

import ec.edu.upse.prestamos.domain.*;
import ec.edu.upse.prestamos.ports.out.SolicitudRepository;
import ec.edu.upse.prestamos.ports.out.UnidadRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integración contra PostgreSQL real (Testcontainers): prueba lo que los fakes NO prueban:
 * esquema Flyway, mapeo JPA y restricciones de la base. Requiere Docker en ejecución.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PersistenciaPostgresTest {

    @Autowired UnidadRepository unidades;
    @Autowired SolicitudRepository solicitudes;

    private static final LocalDateTime BASE = LocalDateTime.of(2030, 1, 15, 8, 0);

    private Unidad nuevaUnidad() {
        String codigo = "T-" + UUID.randomUUID().toString().substring(0, 8);
        return unidades.guardar(Unidad.nueva(codigo, "Proyector de prueba", "Proyector"));
    }

    private Solicitud solicitud(Unidad u, EstadoSolicitud estado, int horaInicio, int horaFin) {
        return new Solicitud(null, u.id(), "ana",
                new Periodo(BASE.withHour(horaInicio), BASE.withHour(horaFin)), estado, BASE, null, null);
    }

    @Test
    void guardaYRecuperaUnaUnidad() {
        Unidad guardada = nuevaUnidad();
        assertNotNull(guardada.id());
        Unidad leida = unidades.buscarPorId(guardada.id()).orElseThrow();
        assertEquals(guardada, leida);
        assertTrue(unidades.existeCodigo(guardada.codigo()));
    }

    @Test
    void guardaActualizaYRecuperaUnaSolicitud() {
        Unidad u = nuevaUnidad();
        Solicitud s = solicitudes.guardar(solicitud(u, EstadoSolicitud.PENDIENTE, 8, 10));
        solicitudes.guardar(s.aprobar(solicitudes.listarPorUnidad(u.id())));

        Solicitud leida = solicitudes.buscarPorId(s.id()).orElseThrow();
        assertEquals(EstadoSolicitud.APROBADA, leida.estado());
        assertEquals(s.periodo(), leida.periodo());
        assertTrue(solicitudes.listarPorSolicitante("ana").stream().anyMatch(x -> x.id().equals(s.id())));
    }

    @Test
    void laBaseRechazaDosAprobadasTraslapadasEnLaMismaUnidad() {
        Unidad u = nuevaUnidad();
        solicitudes.guardar(solicitud(u, EstadoSolicitud.APROBADA, 8, 10));
        assertThrows(DataIntegrityViolationException.class,
                () -> solicitudes.guardar(solicitud(u, EstadoSolicitud.APROBADA, 9, 11)));
    }

    @Test
    void laBaseAceptaPeriodosContiguosYPendientesTraslapadas() {
        Unidad u = nuevaUnidad();
        solicitudes.guardar(solicitud(u, EstadoSolicitud.APROBADA, 8, 10));
        assertDoesNotThrow(() -> solicitudes.guardar(solicitud(u, EstadoSolicitud.APROBADA, 10, 12)));
        assertDoesNotThrow(() -> solicitudes.guardar(solicitud(u, EstadoSolicitud.PENDIENTE, 9, 11)));
    }

    @Test
    void codigoDeUnidadDuplicadoEsRechazadoPorLaBase() {
        Unidad u = nuevaUnidad();
        assertThrows(DataIntegrityViolationException.class,
                () -> unidades.guardar(Unidad.nueva(u.codigo(), "Duplicada", "Proyector")));
    }
}
