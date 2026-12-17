package ar.edu.utn.frba.ddsi.frontend.integration;

import ar.edu.utn.frba.ddsi.frontend.models.dto.EntidadBeneficiariaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadActivaEntidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroEntidadBeneficiariaFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RepresentanteFormDTO;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class EntidadesBeneficiariasRestClient {

    private static final String HEADER_TOKEN_INTERNO = "X-Internal-Token";

    private final RestClient donacionesClient;
    private final String internalToken;

    @Autowired
    public EntidadesBeneficiariasRestClient(
            @Qualifier("donacionesBackendRestClient") RestClient donacionesClient,
            @Value("${app.auth.internal-token:}") String internalToken) {
        this.donacionesClient = donacionesClient;
        this.internalToken = internalToken;
    }

    EntidadesBeneficiariasRestClient(RestClient.Builder builder, String donacionesUrl) {
        this(builder.baseUrl(donacionesUrl).build(), "");
    }

    EntidadesBeneficiariasRestClient(
            RestClient.Builder builder, String donacionesUrl, String internalToken) {
        this(builder.baseUrl(donacionesUrl).build(), internalToken);
    }

    /**
     * Alta de entidad beneficiaria durante el registro público. El usuarioAuthId (la cuenta ya
     * creada en autenticación con el correo de la entidad) se vincula al representante que usa ese
     * mismo correo, o al primero si ninguno coincide; donaciones la activa al persistir.
     */
    public void crearEntidadBeneficiariaDesdeRegistro(
            RegistroEntidadBeneficiariaFormDTO form, Long usuarioAuthId) {
        List<RepresentanteRegistroRequest> representantes =
                representantesDeRegistro(form.getRepresentantes(), form.getEmail(), usuarioAuthId);

        donacionesClient
                .post()
                .uri("/entidades-beneficiarias")
                .header(HEADER_TOKEN_INTERNO, internalToken)
                .body(
                        new EntidadRegistroRequest(
                                form.getRazonSocial(),
                                new DireccionRequest(
                                        form.getCalle(),
                                        form.getAltura(),
                                        form.getCiudad(),
                                        form.getProvincia()),
                                new MedioContactoRequest(form.getTelefono(), "TELEFONO", true),
                                representantes,
                                form.getTipo()))
                .retrieve()
                .toBodilessEntity();
    }

    /**
     * Resuelve el id de la entidad beneficiaria de un usuario de autenticación: el id de la cuenta
     * no es el id de la entidad. Devuelve vacío si el usuario todavía no tiene entidad.
     */
    public Optional<Long> obtenerIdEntidadPorUsuarioAuth(Long usuarioAuthId) {
        try {
            EntidadPorUsuarioResponse respuesta =
                    donacionesClient
                            .get()
                            .uri(
                                    "/entidades-beneficiarias/por-usuario-auth/{usuarioAuthId}",
                                    usuarioAuthId)
                            .retrieve()
                            .body(EntidadPorUsuarioResponse.class);
            return Optional.ofNullable(respuesta).map(EntidadPorUsuarioResponse::id);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    private List<RepresentanteRegistroRequest> representantesDeRegistro(
            List<RepresentanteFormDTO> representantes,
            String emailDeLaEntidad,
            Long usuarioAuthId) {
        int indiceDeLaCuenta = 0;
        for (int i = 0; i < representantes.size(); i++) {
            if (esMismoEmail(representantes.get(i).getEmail(), emailDeLaEntidad)) {
                indiceDeLaCuenta = i;
                break;
            }
        }

        List<RepresentanteRegistroRequest> requests = new ArrayList<>();
        for (int i = 0; i < representantes.size(); i++) {
            RepresentanteFormDTO representante = representantes.get(i);
            requests.add(
                    new RepresentanteRegistroRequest(
                            i == indiceDeLaCuenta ? usuarioAuthId : null,
                            mediosDeRepresentante(
                                    representante.getEmail(), representante.getTelefono())));
        }
        return requests;
    }

    private boolean esMismoEmail(String emailDelRepresentante, String emailBuscado) {
        return emailDelRepresentante != null
                && emailBuscado != null
                && emailBuscado.trim().equalsIgnoreCase(emailDelRepresentante.trim());
    }

    // Un representante puede tener solo teléfono: el correo no es obligatorio a nivel backend.
    private List<MedioContactoRequest> mediosDeRepresentante(String email, String telefono) {
        List<MedioContactoRequest> medios = new ArrayList<>();
        boolean hayEmail = email != null && !email.isBlank();
        if (hayEmail) {
            medios.add(new MedioContactoRequest(email.trim(), "EMAIL", true));
        }
        if (telefono != null && !telefono.isBlank()) {
            medios.add(new MedioContactoRequest(telefono.trim(), "TELEFONO", !hayEmail));
        }
        return medios;
    }

    public List<EntidadBeneficiariaDTO> obtenerEntidadesBeneficiarias() {
        try {
            EntidadResponse[] respuesta =
                    donacionesClient
                            .get()
                            .uri("/entidades-beneficiarias")
                            .retrieve()
                            .body(EntidadResponse[].class);
            if (respuesta == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY, "Respuesta vacía del servicio de donaciones");
            }
            return Arrays.stream(respuesta).map(this::toDTO).toList();
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudieron consultar las entidades beneficiarias",
                    ex);
        }
    }

    public EntidadBeneficiariaDTO obtenerEntidadBeneficiaria(Long id) {
        try {
            EntidadResponse respuesta =
                    donacionesClient
                            .get()
                            .uri("/entidades-beneficiarias/{id}/necesidades-activas", id)
                            .retrieve()
                            .onStatus(
                                    status -> status.value() == 404,
                                    (request, response) -> {
                                        throw new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Entidad beneficiaria no encontrada");
                                    })
                            .body(EntidadResponse.class);
            if (respuesta == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY, "Respuesta vacía del servicio de donaciones");
            }
            return toDTO(respuesta);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "No se pudo consultar la entidad beneficiaria", ex);
        }
    }

    /**
     * Razones sociales de las entidades pedidas, con una consulta por id distinto. Un id que no se
     * puede resolver (no existe o el backend no responde) se omite: quien llama decide el texto de
     * respaldo.
     */
    public Map<Long, String> obtenerRazonesSociales(Collection<Long> ids) {
        Map<Long, String> razonesSociales = new LinkedHashMap<>();
        for (Long id : new LinkedHashSet<>(ids)) {
            if (id != null) {
                razonSocialDe(id).ifPresent(razon -> razonesSociales.put(id, razon));
            }
        }
        return razonesSociales;
    }

    private Optional<String> razonSocialDe(Long id) {
        try {
            EntidadNombreResponse respuesta =
                    donacionesClient
                            .get()
                            .uri("/entidades-beneficiarias/{id}", id)
                            .retrieve()
                            .body(EntidadNombreResponse.class);
            return Optional.ofNullable(respuesta).map(EntidadNombreResponse::razonSocial);
        } catch (RestClientException ex) {
            // Sin nombre para ese id: la entrega se muestra con un texto de respaldo.
            return Optional.empty();
        }
    }

    private EntidadBeneficiariaDTO toDTO(EntidadResponse respuesta) {
        // personasAtendidas queda fuera del contrato: el backend no registra ese dato.
        return new EntidadBeneficiariaDTO(
                respuesta.id(),
                respuesta.razonSocial(),
                respuesta.donacionesTotales(),
                respuesta.necesidadesActivas().stream()
                        .map(
                                necesidad ->
                                        new NecesidadActivaEntidadDTO(
                                                necesidad.id(),
                                                necesidad.categoria(),
                                                necesidad.subcategoria(),
                                                necesidad.descripcion()))
                        .toList());
    }

    private record EntidadResponse(
            Long id,
            String razonSocial,
            long donacionesTotales,
            List<NecesidadResponse> necesidadesActivas) {}

    private record NecesidadResponse(
            Long id, String categoria, String subcategoria, String descripcion) {}

    private record EntidadNombreResponse(Long id, String razonSocial) {}

    private record EntidadRegistroRequest(
            String razonSocial,
            DireccionRequest direccion,
            MedioContactoRequest telefono,
            List<RepresentanteRegistroRequest> representantes,
            String tipo) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record RepresentanteRegistroRequest(
            Long usuarioAuthId, List<MedioContactoRequest> mediosDeContacto) {}

    private record MedioContactoRequest(String valor, String tipo, boolean esDefault) {}

    private record DireccionRequest(String calle, String altura, String ciudad, String provincia) {}

    private record EntidadPorUsuarioResponse(Long id) {}
}
