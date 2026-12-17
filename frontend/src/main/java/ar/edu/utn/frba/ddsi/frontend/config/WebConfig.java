package ar.edu.utn.frba.ddsi.frontend.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class WebConfig {

    /**
     * Las páginas se arman con varios backends: si uno no responde, la vista tiene que caerse
     * rápido para mostrar el aviso de "sin datos" en lugar de quedar colgada.
     */
    private static RestClient.Builder builderConTimeout() {
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder().requestFactory(factory);
    }

    @Bean
    @Qualifier("authBackendRestClient")
    public RestClient authBackendRestClient(@Value("${backend.autenticacion-url}") String baseUrl) {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestInterceptor(new ClientIpPropagationInterceptor())
                .build();
    }

    @Bean("notificacionesBackendRestClient")
    public RestClient notificacionesBackendRestClient(
            @Value("${backend.base-url}") String baseUrl,
            @Qualifier("authBackendRestClient") RestClient authRestClient) {
        return builderConTimeout()
                .baseUrl(baseUrl)
                .requestInterceptor(new ClientIpPropagationInterceptor())
                .requestInterceptor(new TokenPropagationInterceptor())
                .requestInterceptor(new RefreshTokenInterceptor(authRestClient))
                .build();
    }

    @Bean("donacionesBackendRestClient")
    public RestClient donacionesBackendRestClient(
            @Value("${backend.donaciones-url}") String baseUrl,
            @Qualifier("authBackendRestClient") RestClient authRestClient) {
        return builderConTimeout()
                .baseUrl(baseUrl)
                .requestInterceptor(new ClientIpPropagationInterceptor())
                .requestInterceptor(new TokenPropagationInterceptor())
                .requestInterceptor(new RefreshTokenInterceptor(authRestClient))
                .build();
    }

    @Bean("incentivosBackendRestClient")
    public RestClient incentivosBackendRestClient(
            @Value("${backend.incentivos-url}") String baseUrl,
            @Qualifier("authBackendRestClient") RestClient authRestClient) {
        return builderConTimeout()
                .baseUrl(baseUrl)
                .requestInterceptor(new ClientIpPropagationInterceptor())
                .requestInterceptor(new TokenPropagationInterceptor())
                .requestInterceptor(new RefreshTokenInterceptor(authRestClient))
                .build();
    }

    @Bean("logisticaBackendRestClient")
    public RestClient logisticaBackendRestClient(
            @Value("${backend.logistica-url}") String baseUrl,
            @Qualifier("authBackendRestClient") RestClient authRestClient) {
        return builderConTimeout()
                .baseUrl(baseUrl)
                .requestInterceptor(new ClientIpPropagationInterceptor())
                .requestInterceptor(new TokenPropagationInterceptor())
                .requestInterceptor(new RefreshTokenInterceptor(authRestClient))
                .build();
    }

    @Bean
    @Primary
    public RestClient backendRestClient(@Value("${backend.base-url}") String baseUrl) {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestInterceptor(new ClientIpPropagationInterceptor())
                .build();
    }
}
