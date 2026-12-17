package ar.edu.utn.frba.ddsi.frontend.services;

import java.util.Map;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

/** Rechazo del alta con campos relativos a RegistroDonacionFormDTO. */
public class RegistroDonacionRechazadaException extends ResponseStatusException {
    private final Map<String, String> erroresCampos;

    public RegistroDonacionRechazadaException(
            HttpStatusCode status,
            String mensaje,
            Map<String, String> erroresCampos,
            Throwable causa) {
        super(status, mensaje, causa);
        this.erroresCampos = Map.copyOf(erroresCampos);
    }

    public Map<String, String> getErroresCampos() {
        return erroresCampos;
    }
}
