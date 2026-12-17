package ar.edu.utn.frba.ddsi.frontend.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

class AltaUsuarioFilterTest {
    @AfterEach
    void limpiarContexto() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void unErrorRecuperadoPorElControllerSeConservaAunqueDevuelvaHttp200() throws Exception {
        var request = new MockHttpServletRequest("POST", "/registro/donante-humano");
        request.setServletPath("/registro/donante-humano");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        var response = new MockHttpServletResponse();
        new AltaUsuarioFilter()
                .doFilter(
                        request,
                        response,
                        (req, res) ->
                                AltaUsuarioFilter.registrarFallo(
                                        new ResourceAccessException("No disponible")));
        assertEquals(200, response.getStatus());
        assertEquals("error", request.getAttribute("donatrack.alta.resultado"));
    }

    @Test
    void soloInstrumentaLosPostDeAltaManual() {
        var filtro = new AltaUsuarioFilter();
        var request = new MockHttpServletRequest("GET", "/registro/donante-humano");
        request.setServletPath("/registro/donante-humano");
        assertTrue(filtro.shouldNotFilter(request));
        request.setMethod("POST");
        assertFalse(filtro.shouldNotFilter(request));
        request.setServletPath("/login");
        assertTrue(filtro.shouldNotFilter(request));
    }
}
