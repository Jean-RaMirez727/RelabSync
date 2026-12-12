package ec.edu.upse.prestamos.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Spring Data genera la implementación a partir de los nombres de los métodos. */
interface UnidadJpaRepository extends JpaRepository<UnidadEntity, Long> {
    boolean existsByCodigo(String codigo);
    List<UnidadEntity> findAllByOrderByCodigoAsc();
}
