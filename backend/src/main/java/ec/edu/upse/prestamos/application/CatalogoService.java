package ec.edu.upse.prestamos.application;

import ec.edu.upse.prestamos.domain.EstadoUnidad;
import ec.edu.upse.prestamos.domain.Periodo;
import ec.edu.upse.prestamos.domain.ReglaNegocioException;
import ec.edu.upse.prestamos.domain.Unidad;
import ec.edu.upse.prestamos.ports.out.SolicitudRepository;
import ec.edu.upse.prestamos.ports.out.UnidadRepository;

import java.util.List;

/** Casos de uso del catálogo (los usa el LABORATORISTA; la autorización la pone la capa web). */
public class CatalogoService {

    private final UnidadRepository unidades;
    private final SolicitudRepository solicitudes;

    public CatalogoService(UnidadRepository unidades, SolicitudRepository solicitudes) {
        this.unidades = unidades;
        this.solicitudes = solicitudes;
    }

    public Unidad registrar(String codigo, String nombre, String categoria) {
        if (unidades.existeCodigo(codigo)) {
            throw new ReglaNegocioException("Ya existe una unidad con el código " + codigo);
        }
        return unidades.guardar(Unidad.nueva(codigo, nombre, categoria));
    }

    public Unidad actualizar(Long id, String codigo, String nombre, String categoria) {
        Unidad actual = obtener(id);
        if (!actual.codigo().equals(codigo) && unidades.existeCodigo(codigo)) {
            throw new ReglaNegocioException("Ya existe una unidad con el código " + codigo);
        }
        return unidades.guardar(actual.conDatos(codigo, nombre, categoria));
    }

    public Unidad cambiarEstado(Long id, EstadoUnidad estado) {
        return unidades.guardar(obtener(id).conEstado(estado));
    }

    public Unidad obtener(Long id) {
        return unidades.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Unidad " + id + " no encontrada"));
    }

    public List<Unidad> listar() {
        return unidades.listar();
    }

    /** Disponible = operativa y sin solicitudes aprobadas/entregadas que se traslapen con el periodo. */
    public boolean estaDisponible(Long unidadId, Periodo periodo) {
        Unidad unidad = obtener(unidadId);
        return unidad.estaOperativa() && solicitudes.listarPorUnidad(unidadId).stream()
                .filter(s -> s.estado().ocupaUnidad())
                .noneMatch(s -> s.periodo().seTraslapaCon(periodo));
    }
}
