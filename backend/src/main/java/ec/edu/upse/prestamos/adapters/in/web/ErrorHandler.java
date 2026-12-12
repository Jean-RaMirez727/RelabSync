package ec.edu.upse.prestamos.adapters.in.web;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import ec.edu.upse.prestamos.application.RecursoNoEncontradoException;
import ec.edu.upse.prestamos.domain.ReglaNegocioException;

/**
 * Traduce excepciones a respuestas JSON {"error": "..."} con el código HTTP correcto.
 * AccessDeniedException NO se maneja aquí a propósito: Spring Security la convierte en 401/403.
 */
@RestControllerAdvice
public class ErrorHandler {

    private ResponseEntity<Map<String, String>> body(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(Map.of("error", mensaje));
    }

    // Reglas de negocio (traslape, transición inválida, fuera de servicio, vencidos) -> 409
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<Map<String, String>> reglaNegocio(ReglaNegocioException ex) {
        return body(HttpStatus.CONFLICT, ex.getMessage());
    }

    // La base rechazó la operación (aprobaciones simultáneas traslapadas, código duplicado) -> 409
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> dataIntegrity(DataIntegrityViolationException ex) {
        return body(HttpStatus.CONFLICT, "Conflicto de integridad: posible traslape o código duplicado");
    }

    // No existe o no pertenece al usuario (no se revela cuál) -> 404
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> noEncontrado(RecursoNoEncontradoException ex) {
        return body(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // Campos con @NotNull/@NotBlank incumplidos -> 400
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> validacion(MethodArgumentNotValidException ex) {
        String errores = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return body(HttpStatus.BAD_REQUEST, "Datos inválidos: " + errores);
    }

    // JSON mal formado o rechazado al construir el dominio (p. ej. periodo con inicio >= fin) -> 400
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> jsonIlegible(HttpMessageNotReadableException ex) {
        Throwable causa = ex;
        while (causa != null) {
            if (causa instanceof ReglaNegocioException regla) {
                return body(HttpStatus.BAD_REQUEST, regla.getMessage());
            }
            causa = causa.getCause();
        }
        return body(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es un JSON válido o tiene un formato incorrecto");
    }

    // Parámetro con tipo incorrecto (estado inexistente, fecha mal escrita) o faltante -> 400
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> tipoIncorrecto(MethodArgumentTypeMismatchException ex) {
        return body(HttpStatus.BAD_REQUEST, "Valor inválido para el parámetro '" + ex.getName() + "'");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, String>> parametroFaltante(MissingServletRequestParameterException ex) {
        return body(HttpStatus.BAD_REQUEST, "Falta el parámetro '" + ex.getParameterName() + "'");
    }
}
