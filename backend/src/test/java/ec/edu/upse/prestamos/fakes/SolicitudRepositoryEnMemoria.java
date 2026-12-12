package ec.edu.upse.prestamos.fakes;

import ec.edu.upse.prestamos.domain.Solicitud;
import ec.edu.upse.prestamos.ports.out.SolicitudRepository;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/** Fake: datos solo en memoria durante el test. NO prueba JPA ni PostgreSQL. */
public class SolicitudRepositoryEnMemoria implements SolicitudRepository {
    private final Map<Long, Solicitud> datos = new LinkedHashMap<>();
    private final AtomicLong secuencia = new AtomicLong();

    @Override
    public Solicitud guardar(Solicitud s) {
        Solicitud conId = s.id() == null ? s.conId(secuencia.incrementAndGet()) : s;
        datos.put(conId.id(), conId);
        return conId;
    }

    @Override
    public Optional<Solicitud> buscarPorId(Long id) {
        return Optional.ofNullable(datos.get(id));
    }

    @Override
    public List<Solicitud> listar() {
        return List.copyOf(datos.values());
    }

    @Override
    public List<Solicitud> listarPorUnidad(Long unidadId) {
        return datos.values().stream().filter(s -> s.unidadId().equals(unidadId)).toList();
    }

    @Override
    public List<Solicitud> listarPorSolicitante(String solicitante) {
        return datos.values().stream().filter(s -> s.solicitante().equals(solicitante)).toList();
    }
}
