package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria;

import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.EntidadBeneficiariaNecesidadesResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.NecesidadActivaResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import org.springframework.stereotype.Component;

@Component
public class EntidadBeneficiariaNecesidadesMapper {

    public EntidadBeneficiariaNecesidadesResponseDTO toResponse(
            EntidadBeneficiaria entidad, long donacionesTotales) {
        var necesidadesActivas =
                entidad.getNecesidades().stream()
                        .filter(necesidad -> !necesidad.estaSatisfecha())
                        .map(
                                necesidad ->
                                        new NecesidadActivaResponseDTO(
                                                necesidad.getId(),
                                                necesidad
                                                        .getSubcategoria()
                                                        .getCategoria()
                                                        .getNombre(),
                                                necesidad.getSubcategoria().getNombre(),
                                                necesidad.getDescripcion()))
                        .toList();
        return new EntidadBeneficiariaNecesidadesResponseDTO(
                entidad.getId(), entidad.getRazonSocial(), donacionesTotales, necesidadesActivas);
    }
}
