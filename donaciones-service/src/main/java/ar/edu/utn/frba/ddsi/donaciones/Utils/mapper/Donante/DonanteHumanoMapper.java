package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donante;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.DireccionMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.MedioDeContactoMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.DonanteHumanoResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.DonanteResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonanteHumano;
import org.springframework.stereotype.Component;

@Component
public class DonanteHumanoMapper {

    private final MedioDeContactoMapper medioMapper;
    private final DireccionMapper direccionMapper;

    public DonanteHumanoMapper(MedioDeContactoMapper medioMapper, DireccionMapper direccionMapper) {
        this.medioMapper = medioMapper;
        this.direccionMapper = direccionMapper;
    }

    public DonanteHumanoResponseDTO toResponse(DonanteHumano humano) {

        DonanteResponseDTO base =
                new DonanteResponseDTO(
                        humano.getId(),
                        humano.getTipoDocumento(),
                        humano.getDocumento(),
                        medioMapper.toResponseDTOList(humano.getMediosDeContacto()));

        return new DonanteHumanoResponseDTO(
                base,
                humano.getNombre(),
                humano.getApellido(),
                humano.getEdad(),
                humano.getGenero(),
                direccionMapper.toDTO(humano.getDireccion()));
    }
}
