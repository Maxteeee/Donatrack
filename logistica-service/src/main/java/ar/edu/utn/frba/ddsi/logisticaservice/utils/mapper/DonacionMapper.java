package ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.DonacionAsignadaDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.EntidadBeneficiariaDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Direccion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Donacion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.EntidadBeneficiaria;

public class DonacionMapper {

    public static Donacion fromDTO(DonacionAsignadaDTO dto) {
        EntidadBeneficiariaDTO entidadDTO = dto.entidadBeneficiaria();

        Direccion direccion =
                new Direccion(entidadDTO.latitud(), entidadDTO.longitud(), entidadDTO.direccion());

        EntidadBeneficiaria entidad =
                new EntidadBeneficiaria(dto.entidadBeneficiaria().id(), direccion);
        return new Donacion(
                dto.id(),
                entidad,
                dto.cantidadTotalBienes(),
                dto.pesoTotalKg(),
                dto.volumenTotalM3());
    }
}
