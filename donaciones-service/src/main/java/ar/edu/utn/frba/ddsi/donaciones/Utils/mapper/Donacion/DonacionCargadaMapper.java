package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion;

import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada.ActualizarDescripcionDonacionReponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada.CrearDonacionCargadaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada.CrearDonacionReponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada.DonacionCargadaDetalleResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionCargada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class DonacionCargadaMapper {

    private final DonacionSegmentadaMapper donacionSegmentadaMapper;
    private final BienMapper bienMapper = new BienMapper();

    public DonacionCargadaMapper(DonacionSegmentadaMapper donacionSegmentadaMapper) {
        this.donacionSegmentadaMapper = donacionSegmentadaMapper;
    }

    public DonacionCargada toEntity(
            CrearDonacionCargadaRequestDTO dto, Map<Long, SubCategoria> subCategoriasMap) {
        List<Bien> bienes = new ArrayList<>();
        for (int i = 0; i < dto.bienes().size(); i++) {
            var bien = dto.bienes().get(i);
            try {
                bienes.add(bienMapper.toEntity(bien, subCategoriasMap.get(bien.subCategoriaId())));
            } catch (BusinessRuleException ex) {
                if (ex.getCampo() == null) throw ex;
                throw new BusinessRuleException(
                        ex.getMessage(), "bienes[" + i + "]." + ex.getCampo());
            }
        }

        return new DonacionCargada(dto.descripcion(), bienes);
    }

    public CrearDonacionReponseDTO toResponse(DonacionCargada donacion) {

        return new CrearDonacionReponseDTO(
                donacion.getId(),
                donacion.getDescripcion(),
                donacion.getFecha(),
                bienMapper.toResponseDTOList(donacion.getBienes()),
                donacionSegmentadaMapper.toSimpleResponseList(donacion.getDonacionesSegmentadas()));
    }

    public DonacionCargadaDetalleResponseDTO toDetalleResponse(DonacionCargada donacion) {

        return new DonacionCargadaDetalleResponseDTO(
                donacion.getId(),
                donacion.getDescripcion(),
                donacion.getFecha(),
                donacionSegmentadaMapper.toSimpleResponseList(donacion.getDonacionesSegmentadas()));
    }

    public ActualizarDescripcionDonacionReponseDTO toResponseActualizacion(
            DonacionCargada actualizada) {
        return new ActualizarDescripcionDonacionReponseDTO(
                actualizada.getId(),
                actualizada.getDescripcion(),
                actualizada.getFecha(),
                bienMapper.toResponseDTOList(actualizada.getBienes()));
    }
}
