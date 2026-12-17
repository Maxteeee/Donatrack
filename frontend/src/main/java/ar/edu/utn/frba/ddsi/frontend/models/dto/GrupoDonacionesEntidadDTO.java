package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.util.List;

/** Una entrega con sus donaciones, o una donación individual sin entrega asociada. */
public record GrupoDonacionesEntidadDTO(List<DonacionAsignadaDTO> donaciones) {
    public GrupoDonacionesEntidadDTO {
        donaciones = List.copyOf(donaciones);
        if (donaciones.isEmpty()) {
            throw new IllegalArgumentException("El grupo debe contener al menos una donación.");
        }
    }

    public Long entregaId() {
        return donaciones.getFirst().entregaId();
    }

    public String estadoEntrega() {
        return donaciones.getFirst().estadoEntrega();
    }

    public int donacionesEnEntrega() {
        return donaciones.getFirst().donacionesEnEntrega();
    }

    public List<String> fotos() {
        return donaciones.getFirst().fotos();
    }

    public boolean puedeConfirmar() {
        return donaciones.getFirst().puedeConfirmar();
    }

    public boolean puedeCargarFotos() {
        return donaciones.getFirst().puedeCargarFotos();
    }
}
