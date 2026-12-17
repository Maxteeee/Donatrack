package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.LocalDate;
import java.time.Period;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(force = true)
@Embeddable
public class FechaNacimiento {

    @Column(name = "fecha_nacimiento")
    private final LocalDate fecha;

    public FechaNacimiento(LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha no puede ser nula");
        }
        if (fecha.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha no puede ser futura");
        }
        this.fecha = fecha;
    }

    public int calcularEdad() {
        return Period.between(fecha, LocalDate.now()).getYears();
    }
}
