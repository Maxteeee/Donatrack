package ar.edu.utn.frba.ddsi.logisticaservice.dto.response;

public record CamionResponseDTO(
        String id,
        String patente,
        Double volumen,
        Double altura,
        Double capacidadCarga,
        String choferId,
        boolean enRuta,
        boolean rutaIniciada) {}
