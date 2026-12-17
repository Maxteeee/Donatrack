package ar.edu.utn.frba.ddsi.frontend.config;

import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Collections;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

public final class SecurityContextUtils {
    private SecurityContextUtils() {}

    public static void saveAuthentication(
            HttpServletRequest request, HttpSession session, UsuarioDTO usuario) {
        String authority = usuario.rol() != null ? "ROLE_" + usuario.rol().name() : "ROLE_USER";
        Authentication auth =
                new UsernamePasswordAuthenticationToken(
                        usuario,
                        null,
                        Collections.singletonList(new SimpleGrantedAuthority(authority)));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        session.setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
    }
}
