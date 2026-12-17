package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntidadesBeneficiariasRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EntidadBeneficiariaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadActivaEntidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
class EntidadesBeneficiariasPageTest {

    @Autowired private WebApplicationContext context;
    @MockitoBean private AuthRestClient auth;
    @MockitoBean private DonacionesRestClient donacionesClient;
    @MockitoBean private EntidadesBeneficiariasRestClient entidadesClient;
    private MockMvc mvc;

    @BeforeEach
    void prepararMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        when(auth.obtenerUsuarioActual())
                .thenReturn(
                        new UsuarioDTO(
                                1L,
                                "Juan",
                                "Donante",
                                "donante@ejemplo.com",
                                RolUsuario.DONANTE_HUMANO,
                                null));
        var primera =
                new EntidadBeneficiariaDTO(
                        1L,
                        "Entidad de prueba",
                        0,
                        List.of(
                                new NecesidadActivaEntidadDTO(
                                        101L,
                                        "Ropa",
                                        "Abrigos",
                                        "Abrigos de invierno para familias"),
                                new NecesidadActivaEntidadDTO(
                                        102L,
                                        "Alimentos",
                                        "No perecederos",
                                        "Alimentos para el comedor comunitario")));
        var segunda = new EntidadBeneficiariaDTO(2L, "Entidad sin necesidades", 4, List.of());
        when(donacionesClient.obtenerSubcategorias()).thenReturn(List.of());
        when(entidadesClient.obtenerEntidadesBeneficiarias()).thenReturn(List.of(primera, segunda));
        when(entidadesClient.obtenerEntidadBeneficiaria(1L)).thenReturn(primera);
        when(entidadesClient.obtenerEntidadBeneficiaria(2L)).thenReturn(segunda);
    }

    @Test
    void listadoAgrupaCategoriasEnUnaCardPorEntidad() throws Exception {
        mvc.perform(get("/donante/entidades-beneficiarias"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-categorias=\"Alimentos|Ropa\"")))
                .andExpect(content().string(containsString("/js/entidades-beneficiarias.js")))
                .andExpect(content().string(not(containsString("Categorías: Alimentos, Ropa"))))
                .andExpect(content().string(containsString("/donante/entidades-beneficiarias/1")));
    }

    @Test
    void detalleMuestraNecesidadesPorCategoriaYEstadoVacio() throws Exception {
        mvc.perform(get("/donante/entidades-beneficiarias/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Abrigos de invierno para familias")))
                .andExpect(
                        content().string(containsString("Alimentos para el comedor comunitario")))
                .andExpect(
                        content()
                                .string(
                                        not(
                                                containsString(
                                                        "Esta entidad no tiene ninguna necesidad activa."))));

        mvc.perform(get("/donante/entidades-beneficiarias/2"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Esta entidad no tiene ninguna necesidad activa.")));
    }

    @Test
    void listadoVacioMuestraElMensajeDeEntidadesNoRegistradas() throws Exception {
        when(entidadesClient.obtenerEntidadesBeneficiarias()).thenReturn(List.of());
        mvc.perform(get("/donante/entidades-beneficiarias"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Todavía no hay entidades beneficiarias registradas.")));
    }

    @Test
    void propagaEntidadInexistenteYFalloDeConsulta() throws Exception {
        when(entidadesClient.obtenerEntidadBeneficiaria(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        mvc.perform(get("/donante/entidades-beneficiarias/99")).andExpect(status().isNotFound());
        when(entidadesClient.obtenerEntidadesBeneficiarias())
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));
        mvc.perform(get("/donante/entidades-beneficiarias")).andExpect(status().isBadGateway());
    }
}
