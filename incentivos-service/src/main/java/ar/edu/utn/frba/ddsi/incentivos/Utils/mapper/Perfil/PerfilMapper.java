package ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Perfil;

import ar.edu.utn.frba.ddsi.incentivos.dto.responses.PerfilResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import org.springframework.stereotype.Component;

@Component
public class PerfilMapper {

    public PerfilResponseDTO toResponseDTO(Perfil perfil) {
        return new PerfilResponseDTO(
                perfil.getDonanteId(), perfil.getNombre(), perfil.getCategoria().getNombre());
    }
}
