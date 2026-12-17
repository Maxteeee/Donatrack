package ar.edu.utn.frba.ddsi.autenticacion.config;

import ar.edu.utn.frba.ddsi.autenticacion.Utils.JwtUtils;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.Permiso;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";
    private static final String PREFIJO_ROL = "ROLE_";

    private final JwtUtils jwtUtils;
    private final UsuariosRepository usuariosRepository;

    public JwtAuthenticationFilter(JwtUtils jwtUtils, UsuariosRepository usuariosRepository) {
        this.jwtUtils = jwtUtils;
        this.usuariosRepository = usuariosRepository;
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
        if (!jwtUtils.validarToken(token)) {
            return;
        }

        Claims claims = jwtUtils.parsearClaims(token);

        if (jwtUtils.esDeTipoRefresh(claims)) {
            return;
        }

        usuariosRepository
                .buscarPorId(jwtUtils.subjectId(claims))
                .filter(Usuario::estaActivo)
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

    private List<SimpleGrantedAuthority> autoridades(Usuario usuario) {
        List<SimpleGrantedAuthority> autoridades =
                new ArrayList<>(
                        List.of(new SimpleGrantedAuthority(PREFIJO_ROL + usuario.getRol().name())));

        for (Permiso permiso : usuario.getPermisos()) {
            autoridades.add(new SimpleGrantedAuthority(permiso.name()));
        }

        return autoridades;
    }

    private String tokenDe(HttpServletRequest request) {
        String header = request.getHeader("Authorization");

        if (header == null || !header.startsWith(PREFIX)) {
            return null;
        }

        return header.substring(PREFIX.length()).trim();
    }
}
