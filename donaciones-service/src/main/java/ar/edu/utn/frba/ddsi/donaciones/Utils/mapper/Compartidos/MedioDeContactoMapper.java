package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.MedioDeContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.MedioDeContactoResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.MedioDeContacto;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class MedioDeContactoMapper {

    public MedioDeContacto toEntity(MedioDeContactoDTO dto) {

        if (dto == null) return null;

        return new MedioDeContacto(dto.valor(), dto.tipo(), dto.esDefault());
    }

    public List<MedioDeContacto> toEntityList(List<MedioDeContactoDTO> dtos) {

        if (dtos == null) return new ArrayList<>();

        return dtos.stream().map(this::toEntity).toList();
    }

    public MedioDeContactoDTO toDTO(MedioDeContacto medio) {

        if (medio == null) return null;

        return new MedioDeContactoDTO(medio.getValor(), medio.getTipo(), medio.isEsDefault());
    }

    public List<MedioDeContactoDTO> toDTOList(List<MedioDeContacto> medios) {

        if (medios == null) return new ArrayList<>();

        return medios.stream().map(this::toDTO).toList();
    }

    public MedioDeContactoResponseDTO toResponseDTO(MedioDeContacto medio) {

        if (medio == null) return null;

        return new MedioDeContactoResponseDTO(
                medio.getId(), medio.getValor(), medio.getTipo(), medio.isEsDefault());
    }

    public List<MedioDeContactoResponseDTO> toResponseDTOList(List<MedioDeContacto> medios) {

        if (medios == null) return null;

        return medios.stream().map(this::toResponseDTO).toList();
    }
}
