package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion;

import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada.DonacionSegmentadaResumenResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.DonacionDepositoResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.DonacionSegmentadaDetalleResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DonacionSegmentadaMapper {

    private final CambioEstadoMapper cambioEstadoMapper;

    public DonacionSegmentadaMapper(CambioEstadoMapper cambioEstadoMapper) {
        this.cambioEstadoMapper = cambioEstadoMapper;
    }

    // Retorna TODA la informacion de una segmentada
    public DonacionSegmentadaDetalleResponseDTO toResponse(DonacionSegmentada donacion) {

        return new DonacionSegmentadaDetalleResponseDTO(
                donacion.getId(),
                donacion.getSubCategoria().getNombre(),
                donacion.getBienes().size(),
                donacion.getCantidadTotal(),
                donacion.getFecha(),
                donacion.getEstadoActual().nombre(),
                cambioEstadoMapper.toResponseList(donacion.getHistorial()));
    }

    public DonacionDepositoResponseDTO toDepositoResponse(DonacionSegmentada donacion) {
        return new DonacionDepositoResponseDTO(
                donacion.getId(),
                donacion.getDonante().nombre(),
                donacion.getSubCategoria().getNombre(),
                donacion.getCantidadTotal(),
                donacion.getFechaVencimiento(),
                donacion.getEstadoActual().nombre(),
                donacion.getEntidadAsignada() != null
                        ? donacion.getEntidadAsignada().getId()
                        : null,
                donacion.getEntidadAsignada() != null
                        ? donacion.getEntidadAsignada().getRazonSocial()
                        : null,
                donacion.isEsDestacada(),
                donacion.getFecha());
    }

    // Metodo llamado por el DonacionCargadaMapper para devolver Segmentada resumida
    public List<DonacionSegmentadaResumenResponseDTO> toSimpleResponseList(
            List<DonacionSegmentada> segmentadas) {

        if (segmentadas == null) {
            return new ArrayList<>();
        }

        return segmentadas.stream().map(this::toSimpleResponse).toList();
    }

    public DonacionSegmentadaResumenResponseDTO toSimpleResponse(DonacionSegmentada segmentada) {

        return new DonacionSegmentadaResumenResponseDTO(
                segmentada.getId(),
                segmentada.getSubCategoria().getNombre(),
                segmentada.getCantidadTotal());
    }
}
