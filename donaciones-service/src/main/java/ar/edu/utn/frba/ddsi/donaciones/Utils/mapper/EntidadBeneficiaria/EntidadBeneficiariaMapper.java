package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.*;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Necesidades.NecesidadesMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.CrearEntidadBeneficiariaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.EntidadBeneficiariaDetalleDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.EntidadBeneficiariaResumenResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.NecesidadResumenDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class EntidadBeneficiariaMapper {

    private final DireccionMapper direccionMapper;

    private final MedioDeContactoMapper medioMapper;

    private final RepresentanteMapper representanteMapper;

    private final NecesidadesMapper necesidadesMapper;

    public EntidadBeneficiariaMapper(
            DireccionMapper direccionMapper,
            MedioDeContactoMapper medioMapper,
            RepresentanteMapper representanteMapper,
            NecesidadesMapper necesidadesMapper) {
        this.direccionMapper = direccionMapper;
        this.medioMapper = medioMapper;
        this.representanteMapper = representanteMapper;
        this.necesidadesMapper = necesidadesMapper;
    }

    public EntidadBeneficiaria toEntity(CrearEntidadBeneficiariaRequestDTO dto) {

        return new EntidadBeneficiaria(
                dto.razonSocial(),
                direccionMapper.toEntity(dto.direccion()),
                medioMapper.toEntity(dto.telefono()),
                representanteMapper.toEntityListRegistro(dto.representantes()),
                dto.tipo());
    }

    public EntidadBeneficiariaDetalleDTO toResponse(EntidadBeneficiaria entidad) {

        List<NecesidadResumenDTO> necesidades =
                entidad.getNecesidades().stream()
                        .map(
                                n ->
                                        new NecesidadResumenDTO(
                                                n.getId(),
                                                n.getTipo(),
                                                n.getDescripcion(),
                                                n.getSubcategoria().getNombre(),
                                                n.getCantidadSolicitada()))
                        .toList();

        return new EntidadBeneficiariaDetalleDTO(
                entidad.getId(),
                entidad.getRazonSocial(),
                direccionMapper.toDTO(entidad.getDireccion()),
                medioMapper.toDTO(entidad.getTelefono()),
                representanteMapper.toResponseDTOList(entidad.getRepresentantes()),
                entidad.getTipo(),
                necesidades);
    }

    public EntidadBeneficiariaResumenResponseDTO toResponseResumen(
            EntidadBeneficiaria entidadBeneficiaria) {
        return new EntidadBeneficiariaResumenResponseDTO(
                entidadBeneficiaria.getId(), entidadBeneficiaria.getRazonSocial());
    }
}
