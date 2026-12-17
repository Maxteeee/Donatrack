package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteRegistroDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.RepresentanteResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Representante;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RepresentanteMapper {

    private final MedioDeContactoMapper medioMapper;

    public RepresentanteMapper(MedioDeContactoMapper medioMapper) {
        this.medioMapper = medioMapper;
    }

    public Representante toEntity(RepresentanteDTO dto) {

        if (dto == null) return null;

        return new Representante(medioMapper.toEntityList(dto.mediosDeContacto()));
    }

    public Representante toEntity(RepresentanteRegistroDTO dto) {

        if (dto == null) return null;

        Representante representante =
                new Representante(medioMapper.toEntityList(dto.mediosDeContacto()));
        representante.setUsuarioAuthId(dto.usuarioAuthId());

        return representante;
    }

    public List<Representante> toEntityList(List<RepresentanteDTO> dtos) {

        if (dtos == null) return new ArrayList<>();

        return dtos.stream().map(this::toEntity).toList();
    }

    public List<Representante> toEntityListRegistro(List<RepresentanteRegistroDTO> dtos) {

        if (dtos == null) return new ArrayList<>();

        return dtos.stream().map(this::toEntity).toList();
    }

    public RepresentanteDTO toDTO(Representante representante) {

        if (representante == null) {
            return null;
        }

        return new RepresentanteDTO(
                representante.getId(),
                medioMapper.toDTO(representante.getMedioPreferido()),
                medioMapper.toDTOList(representante.getMediosDeContacto()));
    }

    public List<RepresentanteDTO> toDTOList(List<Representante> representantes) {

        if (representantes == null) {
            return new ArrayList<>();
        }

        return representantes.stream().map(this::toDTO).toList();
    }

    public List<RepresentanteResponseDTO> toResponseDTOList(List<Representante> representantes) {

        if (representantes == null) {
            return new ArrayList<>();
        }

        return representantes.stream().map(this::toResponseDTO).toList();
    }

    private RepresentanteResponseDTO toResponseDTO(Representante representante) {
        if (representante == null) {
            return null;
        }

        return new RepresentanteResponseDTO(
                representante.getId(),
                medioMapper.toResponseDTO(representante.getMedioPreferido()),
                medioMapper.toResponseDTOList(representante.getMediosDeContacto()));
    }
}
