package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donante;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.MedioDeContactoMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.RepresentanteMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.DonanteJuridicoResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.DonanteResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonanteJuridico;
import org.springframework.stereotype.Component;

@Component
public class DonanteJuridicoMapper {

    private final MedioDeContactoMapper medioMapper;
    private final RepresentanteMapper representanteMapper;

    public DonanteJuridicoMapper(
            MedioDeContactoMapper medioMapper, RepresentanteMapper representanteMapper) {
        this.medioMapper = medioMapper;
        this.representanteMapper = representanteMapper;
    }

    public DonanteJuridicoResponseDTO toResponse(DonanteJuridico juridico) {

        DonanteResponseDTO base =
                new DonanteResponseDTO(
                        juridico.getId(),
                        juridico.getTipoDocumento(),
                        juridico.getDocumento(),
                        medioMapper.toResponseDTOList(juridico.getMediosDeContacto()));

        return new DonanteJuridicoResponseDTO(
                base,
                juridico.getRazonSocial(),
                juridico.getRubro(),
                juridico.getTipoJuridico(),
                representanteMapper.toResponseDTOList(juridico.getRepresentantes()));
    }
}
