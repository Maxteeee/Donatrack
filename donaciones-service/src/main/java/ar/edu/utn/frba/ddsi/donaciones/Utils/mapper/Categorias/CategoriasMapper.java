package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Categorias;

import ar.edu.utn.frba.ddsi.donaciones.dto.Categorias.CategoriaResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import org.springframework.stereotype.Component;

@Component
public class CategoriasMapper {

    public CategoriaResponseDTO toDTO(Categoria categoria) {
        return new CategoriaResponseDTO(categoria.getId(), categoria.getNombre());
    }
}
