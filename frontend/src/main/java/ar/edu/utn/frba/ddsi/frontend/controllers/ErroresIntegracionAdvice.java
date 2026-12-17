package ar.edu.utn.frba.ddsi.frontend.controllers;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.servlet.ModelAndView;

/** Las integraciones que no tienen un manejo local usan la página de error del frontend. */
@Slf4j
@ControllerAdvice
public class ErroresIntegracionAdvice {
    /** Respeta los estados que otras capas ya eligieron, aunque tengan una causa de integración. */
    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public void estadoYaDefinido(org.springframework.web.server.ResponseStatusException error) {
        throw error;
    }

    @ExceptionHandler(RestClientException.class)
    public Object servicioNoDisponible(RestClientException error, HttpServletRequest request) {
        HttpStatus estado = estadoDe(error);
        boolean rechazoEsperado =
                error instanceof RestClientResponseException respuesta
                        && respuesta.getStatusCode().is4xxClientError()
                        && respuesta.getStatusCode().value() != 408
                        && respuesta.getStatusCode().value() != 429;
        if (!rechazoEsperado) {
            log.warn(
                    "Integración temporalmente no disponible: metodo={}, ruta={}, errorTipo={}",
                    request.getMethod(),
                    request.getRequestURI(),
                    error.getClass().getSimpleName());
        }
        // El polling conserva el último resultado y muestra su aviso de actualización fallida.
        if ("XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return ResponseEntity.status(estado).build();
        }
        return new ModelAndView(
                "error",
                Map.of(
                        "status",
                        estado.value(),
                        "permitirReintento",
                        "GET".equals(request.getMethod())
                                && estado != HttpStatus.NOT_FOUND
                                && estado != HttpStatus.TOO_MANY_REQUESTS),
                estado);
    }

    private HttpStatus estadoDe(RestClientException error) {
        if (error instanceof RestClientResponseException respuesta) {
            int status = respuesta.getStatusCode().value();
            if (status == 404) return HttpStatus.NOT_FOUND;
            if (status == 429) return HttpStatus.TOO_MANY_REQUESTS;
            if (status < 500 && status != 408) return HttpStatus.BAD_GATEWAY;
        }
        return HttpStatus.SERVICE_UNAVAILABLE;
    }
}
