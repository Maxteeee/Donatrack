package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Subcategorias;

import ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias.SubcategoriaResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import org.springframework.stereotype.Component;

@Component
public class SubcategoriasMapper {

    public SubcategoriaResponseDTO toDTO(SubCategoria subCategoria) {
        return new SubcategoriaResponseDTO(
                subCategoria.getId(),
                subCategoria.getNombre(),
                subCategoria.getCategoria().getId(),
                subCategoria.getCategoria().getNombre(),
                subCategoria.getTipoBien(),
                subCategoria.getUnidadMedida());
    }
}
