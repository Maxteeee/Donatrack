package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.Genero;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoMedio;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@DiscriminatorValue("humano")
public class DonanteHumano extends Donante {

    @Column(name = "nombre")
    private String nombre;

    @Column(name = "apellido")
    private String apellido;

    @Embedded private FechaNacimiento fechaNacimiento;

    @Enumerated(EnumType.STRING)
    @Column(name = "genero")
    private Genero genero;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "direccion_id")
    @Setter(AccessLevel.NONE)
    private Direccion direccion;

    @Column(name = "usuario_auth_id")
    private Long usuarioAuthId;

    public DonanteHumano(
            List<MedioDeContacto> mediosDeContacto,
            TipoDocumento tipoDocumento,
            String documento,
            String nombre,
            String apellido,
            FechaNacimiento fechaNacimiento,
            Genero genero,
            Direccion direccion) {

        super(mediosDeContacto, tipoDocumento, documento);

        if (nombre == null || nombre.isBlank()) {
            throw new BusinessRuleException("El donante humano debe tener nombre");
        }
        if (apellido == null || apellido.isBlank()) {
            throw new BusinessRuleException("El donante humano debe tener apellido");
        }

        boolean tieneEmail =
                mediosDeContacto.stream().anyMatch(m -> m.getTipo() == TipoMedio.EMAIL);
        if (!tieneEmail) {
            throw new BusinessRuleException(
                    "El donante humano debe incluir al menos un correo electrónico");
        }

        this.nombre = nombre;
        this.apellido = apellido;
        this.fechaNacimiento = fechaNacimiento;
        this.genero = genero;
        this.direccion = direccion;
    }

    public int getEdad() {
        return fechaNacimiento != null ? fechaNacimiento.calcularEdad() : 0;
    }

    @Override
    public String nombre() {
        return nombre + " " + apellido;
    }
}
