package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria.EntidadBeneficiariaAsignadaMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.DonacionAsignadaResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import org.springframework.stereotype.Component;

@Component
public class DonacionAsignadaMapper {

    private final EntidadBeneficiariaAsignadaMapper entidadMapper;

    public DonacionAsignadaMapper(EntidadBeneficiariaAsignadaMapper entidadMapper) {
        this.entidadMapper = entidadMapper;
    }

    public DonacionAsignadaResponseDTO toDTO(DonacionSegmentada donacion) {

        return new DonacionAsignadaResponseDTO(
                donacion.getId(),
                donacion.getCantidadTotal(),
                donacion.getPesoTotalKg(),
                donacion.getVolumenTotalM3(),
                entidadMapper.toDTO(donacion.getEntidadAsignada()));
    }
}
