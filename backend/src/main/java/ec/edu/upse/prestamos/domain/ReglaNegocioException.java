package ec.edu.upse.prestamos.domain;

/** Se lanza cuando una operación viola una regla del negocio (transición inválida, traslape, etc.). */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
