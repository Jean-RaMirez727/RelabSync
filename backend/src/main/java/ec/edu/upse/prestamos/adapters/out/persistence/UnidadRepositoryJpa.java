package ec.edu.upse.prestamos.adapters.out.persistence;

import ec.edu.upse.prestamos.domain.Unidad;
import ec.edu.upse.prestamos.ports.out.UnidadRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** Adaptador: implementa el puerto del núcleo usando JPA/PostgreSQL. */
@Component
class UnidadRepositoryJpa implements UnidadRepository {

    private final UnidadJpaRepository jpa;

    UnidadRepositoryJpa(UnidadJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Unidad guardar(Unidad unidad) {
        return aDominio(jpa.save(aEntidad(unidad)));
    }

    @Override
    public Optional<Unidad> buscarPorId(Long id) {
        return jpa.findById(id).map(UnidadRepositoryJpa::aDominio);
    }

    @Override
    public boolean existeCodigo(String codigo) {
        return jpa.existsByCodigo(codigo);
    }

    @Override
    public List<Unidad> listar() {
        return jpa.findAllByOrderByCodigoAsc().stream().map(UnidadRepositoryJpa::aDominio).toList();
    }

    static UnidadEntity aEntidad(Unidad u) {
        return new UnidadEntity(u.id(), u.codigo(), u.nombre(), u.categoria(), u.estado());
    }

    static Unidad aDominio(UnidadEntity e) {
        return new Unidad(e.getId(), e.getCodigo(), e.getNombre(), e.getCategoria(), e.getEstado());
    }
}
