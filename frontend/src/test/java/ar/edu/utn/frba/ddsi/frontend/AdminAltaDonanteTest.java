package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthIntegrationException;
import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AdminDonanteHumanoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AdminDonanteJuridicoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.WebApplicationContext;

/**
 * Alta de donantes desde el panel de administración.
 *
 * <p>El alta de un donante tiene que crear la cuenta en autenticación y vincularla al perfil de
 * donaciones: una cuenta sin perfil o un perfil sin cuenta dejan un donante que no puede iniciar
 * sesión ni ver sus donaciones.
 */
@SpringBootTest
class AdminAltaDonanteTest {

    private static final String PASSWORD_INICIAL = "Donatrack2026";

    @Autowired WebApplicationContext context;
    @MockitoBean AuthRestClient auth;
    @MockitoBean DonacionesRestClient donaciones;

    private MockMvc mvc() {
        return MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void elAltaDeUnDonanteHumanoCreaLaCuentaYVinculaElPerfil() throws Exception {
        when(auth.registrar("ana@example.com", PASSWORD_INICIAL, RolUsuario.DONANTE_HUMANO))
                .thenReturn(5L);

        mvc().perform(postHumano())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/ingresos/donante"))
                // La contraseña inicial se muestra para poder comunicársela al donante.
                .andExpect(flash().attribute("mensajeExito", containsString("registrado")))
                .andExpect(flash().attribute("emailTitular", "ana@example.com"))
                .andExpect(flash().attribute("contrasenaTemporal", PASSWORD_INICIAL));

        ArgumentCaptor<AdminDonanteHumanoFormDTO> form =
                ArgumentCaptor.forClass(AdminDonanteHumanoFormDTO.class);
        verify(donaciones).crearDonanteHumano(form.capture(), eq(5L));
        assertEquals(LocalDate.of(1990, 5, 12), form.getValue().getFechaNacimiento());
        assertEquals("Av. Siempre Viva", form.getValue().getCalle());
        verify(auth, never()).darDeBaja(any());
    }

    @Test
    void siAutenticacionRechazaElAltaNoSeCreaElPerfil() throws Exception {
        when(auth.registrar(anyString(), anyString(), any()))
                .thenThrow(new AuthIntegrationException("Ese correo ya está registrado"));

        mvc().perform(postHumano())
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ese correo ya está registrado")));

        verify(donaciones, never()).crearDonanteHumano(any(), any());
        verify(auth, never()).darDeBaja(any());
    }

    @Test
    void siDonacionesNoProcesaElPerfilSeDaDeBajaLaCuenta() throws Exception {
        when(auth.registrar(anyString(), anyString(), any())).thenReturn(5L);
        doThrow(new RestClientException("donaciones caído"))
                .when(donaciones)
                .crearDonanteHumano(any(), eq(5L));

        mvc().perform(postHumano())
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No se pudo registrar el donante")));

        verify(auth).darDeBaja(5L);
    }

    @Test
    void elAltaDeUnDonanteJuridicoUsaElCorreoDelPrimerRepresentante() throws Exception {
        when(auth.registrar(
                        "rep1@example.com",
                        PASSWORD_INICIAL,
                        RolUsuario.REPRESENTANTE_DONANTE_JURIDICO))
                .thenReturn(9L);

        mvc().perform(postJuridico())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/ingresos/donante"))
                .andExpect(flash().attribute("emailTitular", "rep1@example.com"))
                .andExpect(flash().attribute("contrasenaTemporal", PASSWORD_INICIAL));

        ArgumentCaptor<AdminDonanteJuridicoFormDTO> form =
                ArgumentCaptor.forClass(AdminDonanteJuridicoFormDTO.class);
        verify(donaciones).crearDonanteJuridico(form.capture(), eq("rep1@example.com"), eq(9L));
        assertEquals("ONG", form.getValue().getTipoJuridico());
        verify(auth, never()).darDeBaja(any());
    }

    @Test
    void siDonacionesNoProcesaElJuridicoSeDaDeBajaLaCuentaDelRepresentante() throws Exception {
        when(auth.registrar(anyString(), anyString(), any())).thenReturn(9L);
        doThrow(new RestClientException("donaciones caído"))
                .when(donaciones)
                .crearDonanteJuridico(any(), anyString(), eq(9L));

        mvc().perform(postJuridico()).andExpect(status().isOk());

        verify(auth).darDeBaja(9L);
    }

    private MockHttpServletRequestBuilder postHumano() {
        return post("/admin/ingresos/donante")
                .param("nombre", "Ana")
                .param("apellido", "Pérez")
                .param("fechaNacimiento", "12/05/1990")
                .param("genero", "FEMININO")
                .param("tipoDocumento", "DNI")
                .param("documento", "30123456")
                .param("email", "ana@example.com")
                .param("telefono", "1140000000")
                .param("calle", "Av. Siempre Viva")
                .param("altura", "742")
                .param("ciudad", "Springfield")
                .param("provincia", "Buenos Aires");
    }

    private MockHttpServletRequestBuilder postJuridico() {
        return post("/admin/ingresos/donante/juridico")
                .param("razonSocial", "Fundación Prueba")
                .param("tipoJuridico", "ONG")
                .param("tipoDocumento", "CUIT")
                .param("documento", "30-71012345-9")
                .param("email", "ong@example.com")
                .param("calle", "Av. Siempre Viva")
                .param("altura", "742")
                .param("ciudad", "Springfield")
                .param("provincia", "Buenos Aires")
                .param("representantes[0].email", "rep1@example.com")
                .param("representantes[1].email", "rep2@example.com");
    }
}
