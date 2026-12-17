package ar.edu.utn.frba.ddsi.frontend.controllers;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * Las subidas que superan el límite fallan al leer el pedido, antes de elegir un controlador, así
 * que un {@code @ExceptionHandler} dentro del controlador no llega a verlas: hay que atenderlas
 * desde acá.
 */
@ControllerAdvice
public class FotosEntregaAdvice {
    static final String RUTA_ENTREGAS = "/entidad-beneficiaria/entregas/";
    static final String DONACIONES = "/entidad-beneficiaria/donaciones-asignadas";

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String fotosDemasiadoPesadas(
            MaxUploadSizeExceededException ex, HttpServletRequest request) {
        boolean bienes =
                request.getRequestURI()
                        .equals(request.getContextPath() + "/admin/ingresos/donacion");
        if (!bienes
                && !request.getRequestURI().startsWith(request.getContextPath() + RUTA_ENTREGAS)) {
            throw ex;
        }
        RequestContextUtils.getOutputFlashMap(request)
                .put(
                        "error",
                        "Las fotos superan el tamaño permitido (hasta 8 MB cada una y 45 MB por envío). Volvé a seleccionarlas.");
        return "redirect:" + (bienes ? "/admin/ingresos/donacion" : DONACIONES);
    }
}
