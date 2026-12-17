package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoEvento;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class EventoIncentivo {
    private Long donacionId;
    private LocalDate fecha;
    private Integer cantidadBienes; // null en DONACION_EXITOSA
    private List<String> categorias; // null en DONACION_EXITOSA
    private TipoEvento tipoEvento;
}
