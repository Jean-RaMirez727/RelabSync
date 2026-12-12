package ec.edu.upse.prestamos.application;

/** El recurso no existe o no pertenece al usuario (no se revela cuál de los dos). La web lo traduce a 404. */
public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
