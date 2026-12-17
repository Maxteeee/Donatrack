package ar.edu.utn.frba.ddsi.frontend.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntidadesBeneficiariasRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

/**
 * Resolución del perfil del usuario autenticado: el id de la cuenta de autenticación no es el id
 * del donante ni el de la entidad.
 */
class PerfilActualServiceTest {

    private final AuthRestClient auth = mock(AuthRestClient.class);
    private final DonacionesRestClient donaciones = mock(DonacionesRestClient.class);
    private final EntidadesBeneficiariasRestClient entidades =
            mock(EntidadesBeneficiariasRestClient.class);
    private final PerfilActualService service =
            new PerfilActualService(auth, donaciones, entidades);

    @Test
    void resuelveElDonanteDelUsuarioAutenticado() {
        sesionDe(RolUsuario.DONANTE_HUMANO);
        when(donaciones.obtenerIdDonantePorUsuarioAuth(1L)).thenReturn(Optional.of(42L));

        assertEquals(Optional.of(42L), service.donanteActualId());

        verify(entidades, never()).obtenerIdEntidadPorUsuarioAuth(any());
    }

    @Test
    void resuelveLaEntidadDelUsuarioAutenticado() {
        sesionDe(RolUsuario.REPRESENTANTE_ENTIDAD_BENEFICIARIA);
        when(entidades.obtenerIdEntidadPorUsuarioAuth(1L)).thenReturn(Optional.of(7L));

        assertEquals(Optional.of(7L), service.entidadActualId());

        verify(donaciones, never()).obtenerIdDonantePorUsuarioAuth(any());
    }

    @Test
    void sinUsuarioEnSesionNoConsultaElServicioDeDonaciones() {
        when(auth.obtenerUsuarioActual()).thenReturn(null);

        assertEquals(Optional.empty(), service.donanteActualId());
        assertEquals(Optional.empty(), service.entidadActualId());

        verifyNoInteractions(donaciones);
        verifyNoInteractions(entidades);
    }

    @Test
    void usuarioSinPerfilDeDonanteDevuelveVacio() {
        sesionDe(RolUsuario.DONANTE_HUMANO);
        when(donaciones.obtenerIdDonantePorUsuarioAuth(1L)).thenReturn(Optional.empty());

        assertEquals(Optional.empty(), service.donanteActualId());
    }

    @Test
    void siDonacionesNoRespondeElDonanteSeDegradaAVacio() {
        sesionDe(RolUsuario.DONANTE_HUMANO);
        when(donaciones.obtenerIdDonantePorUsuarioAuth(1L))
                .thenThrow(new RestClientException("donaciones caído"));

        assertEquals(Optional.empty(), service.donanteActualId());
    }

    @Test
    void siDonacionesNoRespondeLaEntidadNoSeConfundeConSinEntidad() {
        sesionDe(RolUsuario.REPRESENTANTE_ENTIDAD_BENEFICIARIA);
        when(entidades.obtenerIdEntidadPorUsuarioAuth(1L))
                .thenThrow(new RestClientException("donaciones caído"));

        assertThrows(RestClientException.class, service::entidadActualId);
    }

    private void sesionDe(RolUsuario rol) {
        when(auth.obtenerUsuarioActual())
                .thenReturn(new UsuarioDTO(1L, "Usuario", null, "usuario@example.com", rol, null));
    }
}
