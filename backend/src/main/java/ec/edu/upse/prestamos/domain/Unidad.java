package ec.edu.upse.prestamos.domain;

import java.util.Objects;

/** Una unidad física concreta del catálogo (p. ej. la laptop LAP-001). Inmutable. */
public record Unidad(Long id, String codigo, String nombre, String categoria, EstadoUnidad estado) {

    public Unidad {
        if (codigo == null || codigo.isBlank()) {
            throw new ReglaNegocioException("El código de la unidad es obligatorio");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("El nombre de la unidad es obligatorio");
        }
        Objects.requireNonNull(estado, "El estado de la unidad es obligatorio");
    }

    public static Unidad nueva(String codigo, String nombre, String categoria) {
        return new Unidad(null, codigo, nombre, categoria, EstadoUnidad.OPERATIVA);
    }

    public boolean estaOperativa() {
        return estado == EstadoUnidad.OPERATIVA;
    }

    public Unidad conEstado(EstadoUnidad nuevoEstado) {
        return new Unidad(id, codigo, nombre, categoria, nuevoEstado);
    }

    public Unidad conDatos(String nuevoCodigo, String nuevoNombre, String nuevaCategoria) {
        return new Unidad(id, nuevoCodigo, nuevoNombre, nuevaCategoria, estado);
    }

    public Unidad conId(Long nuevoId) {
        return new Unidad(nuevoId, codigo, nombre, categoria, estado);
    }
}
