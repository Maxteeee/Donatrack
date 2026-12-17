package ar.edu.utn.frba.ddsi.frontend.services;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntidadesBeneficiariasRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

/**
 * Resuelve el perfil (donante o entidad beneficiaria) del usuario autenticado.
 *
 * <p>El id de la cuenta en autenticación no es el id del perfil en donaciones: hay que resolverlo
 * contra el servicio de donaciones con el usuarioAuthId. Se resuelve en cada request para que las
 * páginas nunca operen con el id equivocado. Para el donante, una resolución fallida se trata como
 * "sin perfil": la página muestra su estado vacío en lugar de datos de otra cuenta.
 */
@Service
public class PerfilActualService {

    private static final Logger log = LoggerFactory.getLogger(PerfilActualService.class);

    private final AuthRestClient authRestClient;
    private final DonacionesRestClient donacionesRestClient;
    private final EntidadesBeneficiariasRestClient entidadesRestClient;

    public PerfilActualService(
            AuthRestClient authRestClient,
            DonacionesRestClient donacionesRestClient,
            EntidadesBeneficiariasRestClient entidadesRestClient) {
        this.authRestClient = authRestClient;
        this.donacionesRestClient = donacionesRestClient;
        this.entidadesRestClient = entidadesRestClient;
    }

    /**
     * Id del perfil de donante del usuario autenticado; vacío si no tiene o no se pudo resolver.
     */
    public Optional<Long> donanteActualId() {
        Optional<Long> usuarioAuthId = usuarioAuthId();
        if (usuarioAuthId.isEmpty()) {
            return Optional.empty();
        }

        try {
            return donacionesRestClient.obtenerIdDonantePorUsuarioAuth(usuarioAuthId.get());
        } catch (RestClientException e) {
            log.warn(
                    "No se pudo resolver el perfil de donante del usuario de autenticación {}",
                    usuarioAuthId.get(),
                    e);
            return Optional.empty();
        }
    }

    /**
     * Id de la entidad del usuario autenticado; vacío si no tiene. Si donaciones no responde, se
     * propaga el {@link RestClientException}: decir "no tenés entidad" sería falso.
     */
    public Optional<Long> entidadActualId() {
        Optional<Long> usuarioAuthId = usuarioAuthId();
        if (usuarioAuthId.isEmpty()) {
            return Optional.empty();
        }
        return entidadesRestClient.obtenerIdEntidadPorUsuarioAuth(usuarioAuthId.get());
    }

    private Optional<Long> usuarioAuthId() {
        UsuarioDTO usuario = authRestClient.obtenerUsuarioActual();
        if (usuario == null || usuario.id() == null) {
            return Optional.empty();
        }
        return Optional.of(usuario.id());
    }
}
