package ar.edu.utn.frba.ddsi.common.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.function.Supplier;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

/**
 * Autoriza si el request trae un {@code X-Internal-Token} válido (llamada service-to-service) o si
 * el usuario autenticado es ADMINISTRADOR.
 *
 * <p>Si el token interno no está configurado (vacío), la vía interna queda deshabilitada.
 */
public class InternalTokenOrAdminAuthorizationManager
        implements AuthorizationManager<RequestAuthorizationContext> {

    public static final String HEADER = "X-Internal-Token";
    private static final String ROL_ADMIN = "ROLE_ADMINISTRADOR";

    private final String internalToken;

    public InternalTokenOrAdminAuthorizationManager(String internalToken) {
        this.internalToken = internalToken;
    }

    @Override
    public AuthorizationDecision authorize(
            Supplier<? extends Authentication> authentication,
            RequestAuthorizationContext context) {

        if (tokenInternoValido(context)) {
            return new AuthorizationDecision(true);
        }

        return new AuthorizationDecision(esAdmin(authentication.get()));
    }

    private boolean tokenInternoValido(RequestAuthorizationContext context) {
        String recibido = context.getRequest().getHeader(HEADER);

        if (internalToken == null || internalToken.isBlank() || recibido == null) {
            return false;
        }

        return MessageDigest.isEqual(
                internalToken.getBytes(StandardCharsets.UTF_8),
                recibido.getBytes(StandardCharsets.UTF_8));
    }

    private boolean esAdmin(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream()
                        .anyMatch(authority -> ROL_ADMIN.equals(authority.getAuthority()));
    }
}
