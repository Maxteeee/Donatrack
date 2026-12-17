package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthIntegrationException;
import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntidadesBeneficiariasRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonanteFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonanteJuridicoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroEntidadBeneficiariaFormDTO;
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
 * Registro público: la cuenta se crea en autenticación, el perfil en donaciones y, si el perfil
 * falla, la cuenta se da de baja para no dejar cuentas sin perfil.
 */
@SpringBootTest
class RegistroPageTest {

    @Autowired WebApplicationContext context;
    @MockitoBean AuthRestClient auth;
    @MockitoBean DonacionesRestClient donaciones;
    @MockitoBean EntidadesBeneficiariasRestClient entidades;

    private MockMvc mvc() {
        return MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void losFormulariosPidenLosCamposDelContratoDelBackend() throws Exception {
        mvc().perform(get("/registro/donante-humano"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fecha de nacimiento (dd/mm/aaaa)")))
                .andExpect(content().string(containsString("name=\"fechaNacimiento\"")))
                .andExpect(content().string(containsString("name=\"calle\"")))
                .andExpect(content().string(containsString("name=\"altura\"")))
                .andExpect(content().string(containsString("name=\"provincia\"")))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "<option value=\"FEMININO\">Femenino</option>")));
        mvc().perform(get("/registro/donante-juridico"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"tipoJuridico\"")))
                .andExpect(content().string(containsString("<option value=\"ONG\">ONG</option>")))
                .andExpect(content().string(containsString("data-rep-email")))
                .andExpect(content().string(containsString("data-rep-telefono")));
        mvc().perform(get("/registro/entidad-beneficiaria"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tipo de entidad")))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "<option value=\"COMEDOR\">Comedor</option>")))
                .andExpect(content().string(containsString("name=\"telefono\"")));
    }

    @Test
    void altaDeDonanteHumanoCreaLaCuentaYCreaElPerfilVinculado() throws Exception {
        when(auth.registrar("ana@example.com", "secreto123", RolUsuario.DONANTE_HUMANO))
                .thenReturn(5L);

        mvc().perform(postHumano())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(
                        flash().attribute("mensajeExito", containsString("Tu cuenta fue creada")));

        ArgumentCaptor<RegistroDonanteFormDTO> form =
                ArgumentCaptor.forClass(RegistroDonanteFormDTO.class);
        verify(donaciones).crearDonanteHumanoDesdeRegistro(form.capture(), eq(5L));
        assertEquals(LocalDate.of(1990, 5, 12), form.getValue().getFechaNacimiento());
        assertEquals("Av. Siempre Viva", form.getValue().getCalle());
        verify(auth, never()).darDeBaja(any());
    }

    @Test
    void siDonacionesNoProcesaElAltaDelDonanteSeDaDeBajaLaCuentaYSeVuelveAlFormulario()
            throws Exception {
        when(auth.registrar(anyString(), anyString(), any())).thenReturn(5L);
        doThrow(new RestClientException("donaciones caído"))
                .when(donaciones)
                .crearDonanteHumanoDesdeRegistro(any(), eq(5L));

        mvc().perform(postHumano())
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No pudimos completar tu registro")))
                .andExpect(content().string(containsString("value=\"Ana\"")));

        verify(auth).darDeBaja(5L);
    }

    @Test
    void siAutenticacionRechazaElAltaNoSeCreaPerfilNiSeDaDeBajaNada() throws Exception {
        when(auth.registrar(anyString(), anyString(), any()))
                .thenThrow(new AuthIntegrationException("Ese correo ya está registrado"));

        mvc().perform(postHumano())
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ese correo ya está registrado")))
                .andExpect(content().string(containsString("value=\"Ana\"")));

        verify(donaciones, never()).crearDonanteHumanoDesdeRegistro(any(), any());
        verify(auth, never()).darDeBaja(any());
    }

    @Test
    void contraseniasDistintasNoCreanCuentaNiPerfil() throws Exception {
        mvc().perform(postHumano().param("confirmarContrasenia", "otra123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Las contraseñas no coinciden")));

        verify(auth, never()).registrar(any(), any(), any());
        verifyNoInteractions(donaciones);
    }

    @Test
    void altaDeDonanteJuridicoUsaElCorreoDelPrimerRepresentanteConCorreo() throws Exception {
        when(auth.registrar(
                        "rep1@example.com",
                        "secreto123",
                        RolUsuario.REPRESENTANTE_DONANTE_JURIDICO))
                .thenReturn(9L);

        mvc().perform(postJuridico())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        ArgumentCaptor<RegistroDonanteJuridicoFormDTO> form =
                ArgumentCaptor.forClass(RegistroDonanteJuridicoFormDTO.class);
        verify(donaciones)
                .crearDonanteJuridicoDesdeRegistro(form.capture(), eq("rep1@example.com"), eq(9L));
        assertEquals("ONG", form.getValue().getTipoJuridico());
        assertEquals("1150000000", form.getValue().getRepresentantes().get(1).getTelefono());
        verify(auth, never()).darDeBaja(any());
    }

    @Test
    void siDonacionesNoProcesaElAltaDelJuridicoSeDaDeBajaLaCuenta() throws Exception {
        when(auth.registrar(anyString(), anyString(), any())).thenReturn(9L);
        doThrow(new RestClientException("donaciones caído"))
                .when(donaciones)
                .crearDonanteJuridicoDesdeRegistro(any(), any(), eq(9L));

        mvc().perform(postJuridico())
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No pudimos completar tu registro")));

        verify(auth).darDeBaja(9L);
    }

    @Test
    void representanteSinCorreoNiTelefonoNoAceptaElRegistro() throws Exception {
        mvc().perform(
                        post("/registro/donante-juridico")
                                .param("tipoJuridico", "ONG")
                                .param("razonSocial", "Fundación Prueba")
                                .param("rubro", "Educación")
                                .param("tipoDocumento", "CUIT")
                                .param("numeroDocumento", "30-71012345-9")
                                .param("email", "ong@example.com")
                                .param("calle", "Av. Siempre Viva")
                                .param("altura", "742")
                                .param("ciudad", "Springfield")
                                .param("provincia", "Buenos Aires")
                                .param("contrasenia", "secreto123")
                                .param("confirmarContrasenia", "secreto123")
                                .param("representantes[0].email", "")
                                .param("representantes[0].telefono", "")
                                .param("representantes[1].email", "rep2@example.com"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Agregá un correo o un teléfono para el representante")));

        verify(auth, never()).registrar(any(), any(), any());
    }

    @Test
    void altaDeEntidadCreaLaCuentaYCreaLaEntidadVinculada() throws Exception {
        when(auth.registrar(
                        "comedor@example.com",
                        "secreto123",
                        RolUsuario.REPRESENTANTE_ENTIDAD_BENEFICIARIA))
                .thenReturn(4L);

        mvc().perform(postEntidad())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        ArgumentCaptor<RegistroEntidadBeneficiariaFormDTO> form =
                ArgumentCaptor.forClass(RegistroEntidadBeneficiariaFormDTO.class);
        verify(entidades).crearEntidadBeneficiariaDesdeRegistro(form.capture(), eq(4L));
        assertEquals("COMEDOR", form.getValue().getTipo());
        assertEquals("Springfield", form.getValue().getCiudad());
        verify(auth, never()).darDeBaja(any());
    }

    @Test
    void siDonacionesNoProcesaElAltaDeLaEntidadSeDaDeBajaLaCuentaYElFormularioSigueCompleto()
            throws Exception {
        when(auth.registrar(anyString(), anyString(), any())).thenReturn(4L);
        doThrow(new RestClientException("donaciones caído"))
                .when(entidades)
                .crearEntidadBeneficiariaDesdeRegistro(any(), eq(4L));

        mvc().perform(postEntidad())
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No pudimos completar tu registro")))
                .andExpect(content().string(containsString("value=\"Comedor Sur\"")))
                .andExpect(content().string(containsString("<option value=\"COMEDOR\"")));

        verify(auth).darDeBaja(4L);
    }

    private MockHttpServletRequestBuilder postHumano() {
        return post("/registro/donante-humano")
                .param("nombre", "Ana")
                .param("apellido", "Pérez")
                .param("fechaNacimiento", "12/05/1990")
                .param("genero", "FEMININO")
                .param("tipoDocumento", "DNI")
                .param("numeroDocumento", "30123456")
                .param("calle", "Av. Siempre Viva")
                .param("altura", "742")
                .param("ciudad", "Springfield")
                .param("provincia", "Buenos Aires")
                .param("email", "ana@example.com")
                .param("telefono", "1140000000")
                .param("contrasenia", "secreto123")
                .param("confirmarContrasenia", "secreto123");
    }

    private MockHttpServletRequestBuilder postJuridico() {
        return post("/registro/donante-juridico")
                .param("tipoJuridico", "ONG")
                .param("razonSocial", "Fundación Prueba")
                .param("rubro", "Educación")
                .param("tipoDocumento", "CUIT")
                .param("numeroDocumento", "30-71012345-9")
                .param("email", "ong@example.com")
                .param("calle", "Av. Siempre Viva")
                .param("altura", "742")
                .param("ciudad", "Springfield")
                .param("provincia", "Buenos Aires")
                .param("contrasenia", "secreto123")
                .param("confirmarContrasenia", "secreto123")
                .param("representantes[0].email", "rep1@example.com")
                .param("representantes[1].telefono", "1150000000");
    }

    private MockHttpServletRequestBuilder postEntidad() {
        return post("/registro/entidad-beneficiaria")
                .param("razonSocial", "Comedor Sur")
                .param("tipo", "COMEDOR")
                .param("calle", "Av. Siempre Viva")
                .param("altura", "742")
                .param("ciudad", "Springfield")
                .param("provincia", "Buenos Aires")
                .param("telefono", "1140000000")
                .param("email", "comedor@example.com")
                .param("contrasenia", "secreto123")
                .param("confirmarContrasenia", "secreto123")
                .param("representantes[0].email", "rep@example.com");
    }
}
