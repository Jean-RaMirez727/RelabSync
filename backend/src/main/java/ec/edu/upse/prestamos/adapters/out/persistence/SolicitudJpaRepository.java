package ec.edu.upse.prestamos.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface SolicitudJpaRepository extends JpaRepository<SolicitudEntity, Long> {
    List<SolicitudEntity> findAllByOrderByIdDesc();
    List<SolicitudEntity> findByUnidadIdOrderByInicioAsc(Long unidadId);
    List<SolicitudEntity> findBySolicitanteOrderByIdDesc(String solicitante);
}
