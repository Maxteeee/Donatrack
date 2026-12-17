package ar.edu.utn.frba.ddsi.incentivos.controllers.advice;

import ar.edu.utn.frba.ddsi.incentivos.dto.error.ErrorResponse;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.domain.BusinessRuleException;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.domain.NotFoundException;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.domain.ValidationException;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;

@Slf4j // de lombok para loguear
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public org.springframework.http.ResponseEntity<?> handleStatus(
            org.springframework.web.server.ResponseStatusException ex) {
        return org.springframework.http.ResponseEntity.status(ex.getStatusCode())
                .body(
                        java.util.Map.of(
                                "message",
                                ex.getReason() == null ? "Solicitud inválida" : ex.getReason()));
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NotFoundException ex) {
        return build(404, "not_found", ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ErrorResponse> handleBusinessRule(BusinessRuleException ex) {
        return build(422, "business_rule_violation", ex.getMessage());
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidation(ValidationException ex) {
        return build(400, "validation_error", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Error no controlado: {}", ex.getMessage(), ex);
        return build(500, "internal_error", "Ocurrió un error interno");
    }

    @ExceptionHandler(NoHandlerFoundException.class) // la lanza spring boot solamente
    public ResponseEntity<ErrorResponse> handleNoHandlerFound(NoHandlerFoundException ex) {
        log.debug("Intento de acceso a endpoint inexistente: {}", ex.getRequestURL());
        return build(404, "endpoint_not_found", "El recurso solicitado no esta disponible.");
    }

    private ResponseEntity<ErrorResponse> build(int status, String error, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(error, message, Instant.now()));
    }
}
