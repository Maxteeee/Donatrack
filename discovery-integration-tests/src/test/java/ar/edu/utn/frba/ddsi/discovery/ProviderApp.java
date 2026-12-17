package ar.edu.utn.frba.ddsi.discovery;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication(
        excludeName = {
            "org.springframework.boot.http.client.autoconfigure.imperative.ImperativeHttpClientAutoConfiguration",
            "org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration"
        })
public class ProviderApp {

    @RestController
    static class ProviderController {

        @GetMapping("/hello")
        String hello() {
            return "provider";
        }
    }
}
