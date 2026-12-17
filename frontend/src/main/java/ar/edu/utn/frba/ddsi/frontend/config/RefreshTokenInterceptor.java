package ar.edu.utn.frba.ddsi.frontend.config;

import ar.edu.utn.frba.ddsi.frontend.models.dto.RefreshRequestDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RefreshResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.MotivoAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class RefreshTokenInterceptor implements ClientHttpRequestInterceptor {

    private static final String RETRY_HEADER = "X-Retry-After-Refresh";
    private final RestClient authRestClient;

    public RefreshTokenInterceptor(RestClient authRestClient) {
        this.authRestClient = authRestClient;
    }

    @Override
    public ClientHttpResponse intercept(
            HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        ClientHttpResponse response = execution.execute(request, body);

        if (response.getStatusCode() == HttpStatus.UNAUTHORIZED && !isRetry(request)) {
            String newAccess = tryRefreshAccessToken();
            if (newAccess != null) {
                HttpRequest retryRequest = cloneWithNewToken(request, newAccess);
                response.close();
                return execution.execute(retryRequest, body);
            } else {
                handleRefreshFailure();
            }
        }
        return response;
    }

    private boolean isRetry(HttpRequest request) {
        List<String> retry = request.getHeaders().get(RETRY_HEADER);
        return retry != null && !retry.isEmpty();
    }

    private String tryRefreshAccessToken() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (!(attrs instanceof ServletRequestAttributes)) {
            return null;
        }
        ServletRequestAttributes sra = (ServletRequestAttributes) attrs;
        HttpServletRequest req = sra.getRequest();
        HttpSession session = req.getSession(false);
        if (session == null) {
            return null;
        }
        Object rt = session.getAttribute(SessionConstants.REFRESH_TOKEN);
        if (!(rt instanceof String refreshToken) || refreshToken.isBlank()) {
            return null;
        }

        try {
            RefreshResponseDTO resp =
                    authRestClient
                            .post()
                            .uri("/auth/refresh")
                            .body(new RefreshRequestDTO(refreshToken))
                            .retrieve()
                            .body(RefreshResponseDTO.class);
            if (resp == null || resp.accessToken() == null || resp.accessToken().isBlank()) {
                return null;
            }
            session.setAttribute(SessionConstants.ACCESS_TOKEN, resp.accessToken());
            if (resp.refreshToken() != null && !resp.refreshToken().isBlank()) {
                session.setAttribute(SessionConstants.REFRESH_TOKEN, resp.refreshToken());
            }
            if (resp.expiresIn() != null) {
                session.setAttribute(SessionConstants.EXPIRES_IN, resp.expiresIn());
            }
            return resp.accessToken();
        } catch (Exception e) {
            return null;
        }
    }

    private HttpRequest cloneWithNewToken(HttpRequest original, String newToken) {
        return new HttpRequest() {
            @Override
            public HttpMethod getMethod() {
                return original.getMethod();
            }

            @Override
            public URI getURI() {
                return original.getURI();
            }

            @Override
            public HttpHeaders getHeaders() {
                HttpHeaders headers = new HttpHeaders();
                headers.putAll(original.getHeaders());
                headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + newToken);
                headers.add(RETRY_HEADER, "true");
                return headers;
            }

            @Override
            public java.util.Map<String, Object> getAttributes() {
                return original.getAttributes();
            }
        };
    }

    private void handleRefreshFailure() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (!(attrs instanceof ServletRequestAttributes)) {
            return;
        }
        ServletRequestAttributes sra = (ServletRequestAttributes) attrs;
        HttpServletRequest req = sra.getRequest();
        HttpServletResponse res = sra.getResponse();
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        try {
            if (res != null && !res.isCommitted()) {
                res.sendRedirect(
                        req.getContextPath()
                                + "/login?motivo="
                                + MotivoAcceso.SESION_VENCIDA.name());
            }
        } catch (Exception ignored) {
        }
    }
}
