package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.BienRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada.BienResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import java.util.List;

public class BienMapper {

    public Bien toEntity(BienRequestDTO dto, SubCategoria subCategoria) {
        return new Bien(
                dto.nombre(),
                dto.usado(),
                dto.fechaVencimiento(),
                dto.descripcion(),
                dto.foto(),
                dto.cantidad(),
                subCategoria,
                dto.pesoKg(),
                dto.volumenM3());
    }

    public List<BienResponseDTO> toResponseDTOList(List<Bien> bienes) {
        if (bienes == null) {
            return List.of();
        }

        return bienes.stream().map(this::toResponseDTO).toList();
    }

    private BienResponseDTO toResponseDTO(Bien bien) {
        return new BienResponseDTO(
                bien.getNombre(),
                bien.getUsado(),
                bien.getFechaVencimiento(),
                bien.getDescripcion(),
                bien.getFoto(),
                bien.getCantidad(),
                bien.getSubCategoria());
    }
}
