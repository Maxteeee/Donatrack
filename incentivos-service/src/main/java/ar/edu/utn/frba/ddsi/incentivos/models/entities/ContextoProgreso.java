package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ContextoProgreso {

    private int cantidadActual;
    private LocalDate fechaUltimaActualizacion;
    private List<String> categoriasContadas;
}
