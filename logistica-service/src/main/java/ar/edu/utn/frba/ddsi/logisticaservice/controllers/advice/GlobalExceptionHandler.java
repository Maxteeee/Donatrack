package ar.edu.utn.frba.ddsi.logisticaservice.controllers.advice;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.error.ErrorResponse;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.BusinessRuleException;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.NotFoundException;
import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.ValidationException;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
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

    // Otro servicio (p. ej. Donaciones) no responde: no es un error interno y la operación se
    // puede reintentar cuando vuelva.
    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ErrorResponse> handleServicioNoDisponible(ResourceAccessException ex) {
        log.warn("Servicio dependiente no disponible: {}", ex.getMessage());
        return build(
                503,
                "service_unavailable",
                "Un servicio necesario no está disponible. Intentá de nuevo en unos minutos.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Error no controlado: {}", ex.getMessage(), ex);
        return build(500, "internal_error", "Ocurrió un error interno");
    }

    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void handleAsyncClientDisconnected(AsyncRequestNotUsableException ex) {
        log.debug("Cliente SSE desconectado: {}", ex.getMessage());
    }

    @ExceptionHandler(AsyncRequestTimeoutException.class)
    public void handleSseTimeout(AsyncRequestTimeoutException ex) {
        log.debug("Timeout de conexión SSE: {}", ex.getMessage());
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoHandlerFound(NoHandlerFoundException ex) {
        log.debug("Intento de acceso a endpoint inexistente: {}", ex.getRequestURL());
        return build(404, "endpoint_not_found", "El recurso solicitado no esta disponible.");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException ex) {
        log.debug("Recurso estático no encontrado: {}", ex.getMessage());
        return build(404, "endpoint_not_found", "El recurso solicitado no esta disponible.");
    }

    private ResponseEntity<ErrorResponse> build(int status, String error, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(error, message, Instant.now()));
    }
}
