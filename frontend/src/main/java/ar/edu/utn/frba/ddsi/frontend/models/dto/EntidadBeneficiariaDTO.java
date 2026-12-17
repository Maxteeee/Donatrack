package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.util.List;

public record EntidadBeneficiariaDTO(
        Long id,
        String razonSocial,
        long donacionesTotales,
        List<NecesidadActivaEntidadDTO> necesidadesActivas) {
    public List<String> categorias() {
        return necesidadesActivas.stream()
                .map(NecesidadActivaEntidadDTO::categoria)
                .distinct()
                .sorted()
                .toList();
    }

    public String categoriasFiltro() {
        return String.join("|", categorias());
    }
}
