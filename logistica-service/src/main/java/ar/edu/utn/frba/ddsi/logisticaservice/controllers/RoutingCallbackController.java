package ar.edu.utn.frba.ddsi.logisticaservice.controllers;

import ar.edu.utn.frba.ddsi.logisticaservice.services.RoutingCallbackService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/routing/callback")
@RequiredArgsConstructor
public class RoutingCallbackController {

    private final RoutingCallbackService routingCallbackService;

    @PostMapping
    public ResponseEntity<Void> handleCallback(
            @RequestBody String cuerpo, @RequestHeader("X-Signature") String firma) {

        routingCallbackService.procesarCallback(cuerpo, firma);

        return ResponseEntity.ok().build();
    }
}
