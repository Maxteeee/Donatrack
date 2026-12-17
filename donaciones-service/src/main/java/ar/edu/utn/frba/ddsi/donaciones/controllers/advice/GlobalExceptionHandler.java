package ar.edu.utn.frba.ddsi.donaciones.controllers.advice;

import ar.edu.utn.frba.ddsi.donaciones.dto.error.ErrorResponse;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.ValidationException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.TransicionEstadoInvalidaException;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.servlet.NoHandlerFoundException;

@Slf4j // de lombok para loguear
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public org.springframework.http.ResponseEntity<?> handleArchivoGrande() {
        return org.springframework.http.ResponseEntity.status(413)
                .body(java.util.Map.of("message", "El límite es 10 MB"));
    }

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
        return build(404, "not_found", ex.getMessage(), errorCampo(ex.getCampo(), ex.getMessage()));
    }

    @ExceptionHandler({BusinessRuleException.class, TransicionEstadoInvalidaException.class})
    public ResponseEntity<ErrorResponse> handleBusinessRule(Exception ex) {
        Map<String, String> campos =
                ex instanceof BusinessRuleException regla
                        ? errorCampo(regla.getCampo(), regla.getMessage())
                        : Map.of();
        return build(422, "business_rule_violation", ex.getMessage(), campos);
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

    @ExceptionHandler({HttpStatusCodeException.class, ResourceAccessException.class})
    public ResponseEntity<ErrorResponse> handleIntegracionExterna(Exception ex) {
        log.error("Fallo integracion externa: {}", ex.getMessage(), ex);
        return build(
                502,
                "dependencia_externa_error",
                "Fallo la comunicacion con un servicio externo: " + ex.getMessage());
    }

    @ExceptionHandler(NoHandlerFoundException.class) // la lanza spring boot solamente
    public ResponseEntity<ErrorResponse> handleNoHandlerFound(NoHandlerFoundException ex) {
        log.debug("Intento de acceso a endpoint inexistente: {}", ex.getRequestURL());
        return build(404, "endpoint_not_found", "El recurso solicitado no esta disponible.");
    }

    // JAKARTA: validaciones de las requests
    @ExceptionHandler({
        MethodArgumentNotValidException.class,
        ConstraintViolationException.class,
        BindException.class,
        HttpMessageNotReadableException.class
    })
    public ResponseEntity<ErrorResponse> handleDTOsValidations(Exception ex) {
        String message = this.dto_validation_message(ex);
        Map<String, String> campos = new LinkedHashMap<>();
        if (ex instanceof BindException binding) {
            binding.getFieldErrors()
                    .forEach(
                            error ->
                                    campos.putIfAbsent(
                                            error.getField(),
                                            error.getDefaultMessage() == null
                                                    ? "Revisá este campo"
                                                    : error.getDefaultMessage()));
        } else if (ex instanceof ConstraintViolationException constraint) {
            constraint
                    .getConstraintViolations()
                    .forEach(
                            error ->
                                    campos.putIfAbsent(
                                            error.getPropertyPath().toString(),
                                            error.getMessage()));
        }
        return build(400, "dto_validation_error", message, campos);
    }

    private Map<String, String> errorCampo(String campo, String mensaje) {
        return campo == null ? Map.of() : Map.of(campo, mensaje);
    }

    private ResponseEntity<ErrorResponse> build(
            int status, String error, String message, Map<String, String> campos) {
        return ResponseEntity.status(status)
                .body(new ErrorResponse(error, message, Instant.now(), campos));
    }

    private ResponseEntity<ErrorResponse> build(int status, String error, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(error, message, Instant.now()));
    }

    private String dto_validation_message(Exception ex) {
        if (ex instanceof MethodArgumentNotValidException manve) {

            return manve.getBindingResult().getFieldErrors().stream()
                    .map(error -> error.getField() + ": " + error.getDefaultMessage())
                    .findFirst()
                    .orElse("Request inválido");
        }

        if (ex instanceof ConstraintViolationException cve) {

            return cve.getConstraintViolations().stream()
                    .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                    .findFirst()
                    .orElse("Request inválido");
        }

        if (ex instanceof BindException be) {

            return be.getBindingResult().getFieldErrors().stream()
                    .map(error -> error.getField() + ": " + error.getDefaultMessage())
                    .findFirst()
                    .orElse("Request inválido");
        }

        if (ex instanceof HttpMessageNotReadableException) {
            return "El cuerpo de la request es inválido o tiene un formato incorrecto";
        }

        return "Error de validación";
    }
}
