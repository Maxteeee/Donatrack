package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion;

import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.ActualizarEstadoDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EventoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import org.springframework.stereotype.Component;

@Component
public class EventoDonacionMapper {

    private final EntidadBeneficiariaRepository entidadBeneficiariaRepository;

    public EventoDonacionMapper(EntidadBeneficiariaRepository entidadBeneficiariaRepository) {
        this.entidadBeneficiariaRepository = entidadBeneficiariaRepository;
    }

    public EventoDonacion toEntity(ActualizarEstadoDonacionRequestDTO dto) {
        EntidadBeneficiaria entidadAsignada = null;
        if (dto.entidadId() != null) {
            entidadAsignada =
                    entidadBeneficiariaRepository
                            .buscarPorId(dto.entidadId())
                            .orElseThrow(
                                    () ->
                                            new NotFoundException(
                                                    "No se encontró entidad con id: "
                                                            + dto.entidadId()));
        }
        return new EventoDonacion(entidadAsignada, dto.evento(), dto.motivo());
    }
}
