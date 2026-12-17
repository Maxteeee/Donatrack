package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada;

// Es un DTO de segmentada RESUMIDO
// Este DTO se devuelve cuando hacen un GET de su donacion padre
public record DonacionSegmentadaResumenResponseDTO(
        Long id, String subCategoria, Double cantidadTotal) {}
