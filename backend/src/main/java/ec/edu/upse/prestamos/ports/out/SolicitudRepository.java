package ec.edu.upse.prestamos.ports.out;

import ec.edu.upse.prestamos.domain.Solicitud;

import java.util.List;
import java.util.Optional;

public interface SolicitudRepository {
    Solicitud guardar(Solicitud solicitud);
    Optional<Solicitud> buscarPorId(Long id);
    List<Solicitud> listar();
    List<Solicitud> listarPorUnidad(Long unidadId);
    List<Solicitud> listarPorSolicitante(String solicitante);
}
