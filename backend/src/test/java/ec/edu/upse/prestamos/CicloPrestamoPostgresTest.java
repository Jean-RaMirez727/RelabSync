package ec.edu.upse.prestamos;

import ec.edu.upse.prestamos.application.CatalogoService;
import ec.edu.upse.prestamos.application.SolicitudService;
import ec.edu.upse.prestamos.domain.*;
import ec.edu.upse.prestamos.ports.out.SolicitudRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Ciclo completo con los casos de uso REALES conectados a PostgreSQL (beans de Spring).
 * Complementa el smoke HTTP que se hará con el Integrante 2.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CicloPrestamoPostgresTest {

    @Autowired CatalogoService catalogo;
    @Autowired SolicitudService service;
    @Autowired SolicitudRepository repositorio;

    @Test
    void reservaAprobacionEntregaDevolucionPersisten() {
        String codigo = "LAP-" + UUID.randomUUID().toString().substring(0, 6);
        Unidad laptop = catalogo.registrar(codigo, "Laptop de prueba", "Laptop");
        LocalDateTime manana = LocalDateTime.now().plusDays(1).withNano(0);
        Periodo periodo = new Periodo(manana, manana.plusHours(4));

        Solicitud s = service.crear("solicitante.demo", laptop.id(), periodo);
        service.aprobar(s.id());
        service.entregar(s.id());
        service.devolver(s.id());

        Solicitud enBase = repositorio.buscarPorId(s.id()).orElseThrow();
        assertEquals(EstadoSolicitud.DEVUELTA, enBase.estado());
        assertNotNull(enBase.entregadaEn());
        assertNotNull(enBase.devueltaEn());
    }
}
