package ar.edu.utn.frba.ddsi.logisticaservice.dto.response;

public record EntidadBeneficiariaDTO(
        Long id, String razonSocial, String direccion, Double latitud, Double longitud) {}
