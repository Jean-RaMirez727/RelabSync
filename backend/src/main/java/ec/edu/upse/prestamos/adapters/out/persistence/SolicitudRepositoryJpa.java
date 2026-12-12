package ec.edu.upse.prestamos.adapters.out.persistence;

import ec.edu.upse.prestamos.domain.Periodo;
import ec.edu.upse.prestamos.domain.Solicitud;
import ec.edu.upse.prestamos.ports.out.SolicitudRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** Adaptador: implementa el puerto del núcleo usando JPA/PostgreSQL. */
@Component
class SolicitudRepositoryJpa implements SolicitudRepository {

    private final SolicitudJpaRepository jpa;

    SolicitudRepositoryJpa(SolicitudJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Solicitud guardar(Solicitud solicitud) {
        return aDominio(jpa.save(aEntidad(solicitud)));
    }

    @Override
    public Optional<Solicitud> buscarPorId(Long id) {
        return jpa.findById(id).map(SolicitudRepositoryJpa::aDominio);
    }

    @Override
    public List<Solicitud> listar() {
        return jpa.findAllByOrderByIdDesc().stream().map(SolicitudRepositoryJpa::aDominio).toList();
    }

    @Override
    public List<Solicitud> listarPorUnidad(Long unidadId) {
        return jpa.findByUnidadIdOrderByInicioAsc(unidadId).stream().map(SolicitudRepositoryJpa::aDominio).toList();
    }

    @Override
    public List<Solicitud> listarPorSolicitante(String solicitante) {
        return jpa.findBySolicitanteOrderByIdDesc(solicitante).stream().map(SolicitudRepositoryJpa::aDominio).toList();
    }

    static SolicitudEntity aEntidad(Solicitud s) {
        return new SolicitudEntity(s.id(), s.unidadId(), s.solicitante(),
                s.periodo().inicio(), s.periodo().fin(), s.estado(),
                s.creadaEn(), s.entregadaEn(), s.devueltaEn());
    }

    static Solicitud aDominio(SolicitudEntity e) {
        return new Solicitud(e.getId(), e.getUnidadId(), e.getSolicitante(),
                new Periodo(e.getInicio(), e.getFin()), e.getEstado(),
                e.getCreadaEn(), e.getEntregadaEn(), e.getDevueltaEn());
    }
}
