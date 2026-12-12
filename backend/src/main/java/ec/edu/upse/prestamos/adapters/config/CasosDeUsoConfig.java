package ec.edu.upse.prestamos.adapters.config;

import ec.edu.upse.prestamos.application.CatalogoService;
import ec.edu.upse.prestamos.application.SolicitudService;
import ec.edu.upse.prestamos.ports.out.SolicitudRepository;
import ec.edu.upse.prestamos.ports.out.UnidadRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Shell: aquí Spring construye los casos de uso (que no conocen Spring) y les inyecta
 * los adaptadores JPA y el reloj real. Los controladores (Integrante 2) reciben estos beans.
 * Las transacciones van en los controladores con @Transactional (shell), no en el núcleo.
 */
@Configuration
public class CasosDeUsoConfig {

    @Bean
    Clock reloj() {
        return Clock.systemDefaultZone();
    }

    @Bean
    CatalogoService catalogoService(UnidadRepository unidades, SolicitudRepository solicitudes) {
        return new CatalogoService(unidades, solicitudes);
    }

    @Bean
    SolicitudService solicitudService(SolicitudRepository solicitudes, UnidadRepository unidades, Clock reloj) {
        return new SolicitudService(solicitudes, unidades, reloj);
    }
}
