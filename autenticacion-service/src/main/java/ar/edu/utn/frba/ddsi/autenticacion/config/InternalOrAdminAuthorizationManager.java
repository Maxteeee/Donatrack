package ar.edu.utn.frba.ddsi.autenticacion.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.function.Supplier;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

@Component
public class InternalOrAdminAuthorizationManager
        implements AuthorizationManager<RequestAuthorizationContext> {

    public static final String HEADER = "X-Internal-Token";
    private static final String ROL_ADMIN = "ROLE_ADMINISTRADOR";

    private final AutenticacionProperties properties;

    public InternalOrAdminAuthorizationManager(AutenticacionProperties properties) {
        this.properties = properties;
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
        String esperado = properties.internalToken();
        String recibido = context.getRequest().getHeader(HEADER);

        if (esperado == null || esperado.isBlank() || recibido == null) {
            return false;
        }

        return MessageDigest.isEqual(
                esperado.getBytes(StandardCharsets.UTF_8),
                recibido.getBytes(StandardCharsets.UTF_8));
    }

    private boolean esAdmin(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream()
                        .anyMatch(authority -> ROL_ADMIN.equals(authority.getAuthority()));
    }
}
