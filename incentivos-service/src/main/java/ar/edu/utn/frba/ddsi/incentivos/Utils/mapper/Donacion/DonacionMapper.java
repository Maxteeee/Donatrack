package ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Donacion;

import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Bien.BienMapper;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.RegistrarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Bien;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Donacion;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DonacionMapper {

    private final BienMapper bienMapper;

    public Donacion toEntity(RegistrarDonacionRequestDTO dto) {
        List<Bien> bienes =
                dto.bienes() == null
                        ? List.of()
                        : dto.bienes().stream().map(bienMapper::toEntity).toList();

        return new Donacion(dto.donacionId(), dto.fecha(), bienes, dto.donanteId());
    }
}
