package ec.edu.upse.prestamos.ports.out;

import ec.edu.upse.prestamos.domain.Unidad;

import java.util.List;
import java.util.Optional;

public interface UnidadRepository {
    Unidad guardar(Unidad unidad);
    Optional<Unidad> buscarPorId(Long id);
    boolean existeCodigo(String codigo);
    List<Unidad> listar();
}
