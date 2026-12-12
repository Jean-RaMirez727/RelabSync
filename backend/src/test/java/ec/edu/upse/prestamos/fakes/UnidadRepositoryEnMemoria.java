package ec.edu.upse.prestamos.fakes;

import ec.edu.upse.prestamos.domain.Unidad;
import ec.edu.upse.prestamos.ports.out.UnidadRepository;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/** Fake: datos solo en memoria durante el test. NO prueba JPA ni PostgreSQL. */
public class UnidadRepositoryEnMemoria implements UnidadRepository {
    private final Map<Long, Unidad> datos = new LinkedHashMap<>();
    private final AtomicLong secuencia = new AtomicLong();

    @Override
    public Unidad guardar(Unidad u) {
        Unidad conId = u.id() == null ? u.conId(secuencia.incrementAndGet()) : u;
        datos.put(conId.id(), conId);
        return conId;
    }

    @Override
    public Optional<Unidad> buscarPorId(Long id) {
        return Optional.ofNullable(datos.get(id));
    }

    @Override
    public boolean existeCodigo(String codigo) {
        return datos.values().stream().anyMatch(u -> u.codigo().equals(codigo));
    }

    @Override
    public List<Unidad> listar() {
        return List.copyOf(datos.values());
    }
}
