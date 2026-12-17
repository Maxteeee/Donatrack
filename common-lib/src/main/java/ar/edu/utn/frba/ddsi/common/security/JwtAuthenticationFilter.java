package ar.edu.utn.frba.ddsi.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filtro stateless que autentica cada request con el JWT del header {@code Authorization: Bearer}.
 *
 * <p>Además acepta el token por query param ({@code ?token=...}), únicamente pensado para los
 * endpoints SSE de logística, donde el navegador no puede mandar headers con EventSource.
 *
 * <p>Si el token no está presente o no es válido, el request sigue sin autenticar y el entry point
 * responde 401 cuando el endpoint lo requiera.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";
    private static final String PREFIJO_ROL = "ROLE_";
    private static final String PARAMETRO_TOKEN = "token";

    private final JwtTokenValidator jwtTokenValidator;

    public JwtAuthenticationFilter(JwtTokenValidator jwtTokenValidator) {
        this.jwtTokenValidator = jwtTokenValidator;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String token = tokenDe(request);

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            autenticar(token, request);
        }

        filterChain.doFilter(request, response);
    }

    private void autenticar(String token, HttpServletRequest request) {
        jwtTokenValidator
                .validar(token)
                .ifPresent(
                        usuario -> {
                            var authentication =
                                    new UsernamePasswordAuthenticationToken(
                                            usuario, null, autoridades(usuario));
                            authentication.setDetails(
                                    new WebAuthenticationDetailsSource().buildDetails(request));
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                        });
    }

    private List<GrantedAuthority> autoridades(UsuarioAutenticado usuario) {
        List<GrantedAuthority> autoridades = new ArrayList<>();
        autoridades.add(new SimpleGrantedAuthority(PREFIJO_ROL + usuario.rol()));

        if (usuario.permisos() != null) {
            for (String permiso : usuario.permisos()) {
                autoridades.add(new SimpleGrantedAuthority(permiso));
            }
        }

        return autoridades;
    }

    private String tokenDe(HttpServletRequest request) {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith(PREFIX)) {
            String token = header.substring(PREFIX.length()).trim();
            return token.isEmpty() ? null : token;
        }

        // Fallback para SSE: EventSource no puede mandar el header Authorization.
        String tokenPorQuery = request.getParameter(PARAMETRO_TOKEN);
        if (tokenPorQuery != null && !tokenPorQuery.isBlank()) {
            return tokenPorQuery.trim();
        }

        return null;
    }
}
