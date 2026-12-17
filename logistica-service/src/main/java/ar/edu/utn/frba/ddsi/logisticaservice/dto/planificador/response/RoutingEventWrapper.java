package ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RoutingEventWrapper<T>(
        @JsonProperty("event_id") String eventId,
        @JsonProperty("event_type") String eventType,
        @JsonProperty("request_id") String requestId,
        String timestamp,
        T data) {}
