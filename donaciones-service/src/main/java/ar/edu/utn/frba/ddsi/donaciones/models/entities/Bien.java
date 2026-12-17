package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "bien")
public class Bien {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "nombre")
    private String nombre;

    @Column(name = "usado")
    private Boolean usado;

    @Column(name = "fecha_vencimiento")
    private LocalDate fechaVencimiento;

    @Column(nullable = false, name = "descripcion")
    private String descripcion;

    @Column(name = "foto")
    private String foto;

    @Column(name = "cantidad")
    private Double cantidad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subcategoria_id", nullable = false)
    private SubCategoria subCategoria;

    @Column(nullable = false, name = "peso_kg")
    private Double pesoKg;

    @Column(nullable = false, name = "volumen_m3")
    private Double volumenM3;

    public Bien(
            String nombre,
            Boolean usado,
            LocalDate fechaVencimiento,
            String descripcion,
            String foto,
            Double cantidad,
            SubCategoria subCategoria,
            Double pesoKg,
            Double volumenM3) {

        if (cantidad == null || cantidad <= 0)
            throw new BusinessRuleException("La cantidad debe ser mayor a 0", "cantidad");
        if (subCategoria == null)
            throw new BusinessRuleException("La subcategoría es obligatoria", "subCategoriaId");
        if (nombre == null || nombre.isBlank())
            throw new BusinessRuleException("El nombre del bien es obligatorio", "nombre");
        if (descripcion == null || descripcion.isBlank())
            throw new BusinessRuleException("La descripción es obligatoria", "descripcion");
        if (pesoKg == null || pesoKg <= 0)
            throw new BusinessRuleException("El peso debe ser mayor a 0", "pesoKg");
        if (volumenM3 == null || volumenM3 <= 0)
            throw new BusinessRuleException("El volumen debe ser mayor a 0", "volumenM3");

        subCategoria.validarBienSegunSubcategoria(fechaVencimiento, usado);

        this.nombre = nombre;
        this.usado = usado;
        this.fechaVencimiento = fechaVencimiento;
        this.descripcion = descripcion;
        this.foto = foto;
        this.cantidad = cantidad;
        this.subCategoria = subCategoria;
        this.pesoKg = pesoKg;
        this.volumenM3 = volumenM3;
    }

    public Double getPesoTotalKg() {
        if (pesoKg == null) return 0.0;
        return cantidad * pesoKg;
    }

    public Double getVolumenTotalM3() {
        if (volumenM3 == null) return 0.0;
        return cantidad * volumenM3;
    }
}
