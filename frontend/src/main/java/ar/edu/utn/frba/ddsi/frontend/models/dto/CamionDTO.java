package ar.edu.utn.frba.ddsi.frontend.models.dto;

public record CamionDTO(
        String id,
        String patente,
        Double volumen,
        Double altura,
        Double capacidadCarga,
        String choferId,
        boolean enRuta,
        boolean rutaIniciada) {
    public CamionDTO(
            String id,
            String patente,
            Double volumen,
            Double altura,
            Double capacidadCarga,
            String choferId,
            boolean enRuta) {
        this(id, patente, volumen, altura, capacidadCarga, choferId, enRuta, false);
    }

    public CamionDTO(
            String id,
            String patente,
            Double volumen,
            Double altura,
            Double capacidadCarga,
            boolean enRuta) {
        this(id, patente, volumen, altura, capacidadCarga, null, enRuta, false);
    }
}
