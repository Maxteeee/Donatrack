package ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record DeliveryDTO(
        String deliveryCode,
        Double latitude,
        Double longitude,
        String address,
        @JsonProperty("WeightKg") Double weightKg,
        @JsonProperty("VolumeM3") Double volumeM3) {}
