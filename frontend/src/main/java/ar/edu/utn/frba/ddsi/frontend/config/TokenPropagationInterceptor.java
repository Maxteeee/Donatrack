package ar.edu.utn.frba.ddsi.frontend.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class TokenPropagationInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(
            HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        Optional<String> accessToken = getAccessTokenFromSession();
        if (accessToken.isPresent()) {
            request.getHeaders().add(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken.get());
        }
        return execution.execute(request, body);
    }

    private Optional<String> getAccessTokenFromSession() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (!(attrs instanceof ServletRequestAttributes)) {
            return Optional.empty();
        }
        HttpServletRequest req = ((ServletRequestAttributes) attrs).getRequest();
        HttpSession session = req.getSession(false);
        if (session == null) {
            return Optional.empty();
        }
        Object token = session.getAttribute(SessionConstants.ACCESS_TOKEN);
        return (token instanceof String s && !s.isBlank()) ? Optional.of(s) : Optional.empty();
    }
}
