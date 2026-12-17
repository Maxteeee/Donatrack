package ar.edu.utn.frba.ddsi.discovery;

import ar.edu.utn.frba.ddsi.common.discovery.DiscoveryClientConfig;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.http.client.autoconfigure.imperative.ImperativeHttpClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication(
        exclude = {ImperativeHttpClientAutoConfiguration.class, RestClientAutoConfiguration.class})
@Import(DiscoveryClientConfig.class)
public class ConsumerApp {

    @Bean
    @LoadBalanced
    RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
