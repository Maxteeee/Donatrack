package ar.edu.utn.frba.ddsi.frontend.controllers;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.FlashMap;

class FotosEntregaAdviceTest {
    private final FotosEntregaAdvice advice = new FotosEntregaAdvice();
    private final MaxUploadSizeExceededException excedida =
            new MaxUploadSizeExceededException(8L * 1024 * 1024);

    @Test
    void subidaExcedidaDeUnaEntregaVuelveAlListadoConElMotivo() {
        var request =
                new MockHttpServletRequest("POST", "/entidad-beneficiaria/entregas/1/confirmar");
        var flash = new FlashMap();
        request.setAttribute(DispatcherServlet.OUTPUT_FLASH_MAP_ATTRIBUTE, flash);

        String vista = advice.fotosDemasiadoPesadas(excedida, request);

        assertEquals("redirect:/entidad-beneficiaria/donaciones-asignadas", vista);
        assertTrue(flash.get("error").toString().contains("8 MB"));
    }

    @Test
    void subidaExcedidaEnOtraPantallaNoSeRedirigeAlPortalDeEntidad() {
        var request = new MockHttpServletRequest("POST", "/donante/otra-subida");

        assertSame(
                excedida,
                assertThrows(
                        MaxUploadSizeExceededException.class,
                        () -> advice.fotosDemasiadoPesadas(excedida, request)));
    }
}
