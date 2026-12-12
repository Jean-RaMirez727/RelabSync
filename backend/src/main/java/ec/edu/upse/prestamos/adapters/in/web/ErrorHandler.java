package ec.edu.upse.prestamos.adapters.in.web;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import ec.edu.upse.prestamos.application.RecursoNoEncontradoException;
import ec.edu.upse.prestamos.domain.ReglaNegocioException;

@RestControllerAdvice
public class ErrorHandler {

    // Método auxiliar para armar la respuesta JSON
    private ResponseEntity<Map<String, String>> body(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(Map.of("error", mensaje));
    }

    // 1. Errores de reglas de negocio (traslapes, unidad fuera de servicio, etc.) -> 409
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<Map<String, String>> reglaNegocio(ReglaNegocioException ex) {
        return body(HttpStatus.CONFLICT, ex.getMessage());
    }

    // 2. Errores de integridad de la base de datos (choques simultáneos) -> 409
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> dataIntegrity(DataIntegrityViolationException ex) {
        return body(HttpStatus.CONFLICT, "Conflicto de integridad: posible traslape o código duplicado");
    }

    // 3. Recursos no encontrados o ajenos -> 404
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> noEncontrado(RecursoNoEncontradoException ex) {
        return body(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // 4. Errores de validación de datos (JSON mal formado, falta un campo) -> 400
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> validacion(MethodArgumentNotValidException ex) {
        String errores = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        return body(HttpStatus.BAD_REQUEST, "Datos inválidos: " + errores);
    }
}