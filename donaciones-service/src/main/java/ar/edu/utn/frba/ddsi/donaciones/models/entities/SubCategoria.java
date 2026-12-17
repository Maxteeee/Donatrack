package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor
@Entity
@Table(name = "subcategoria")
public class SubCategoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @EqualsAndHashCode.Include
    @Column(nullable = false, name = "nombre")
    private String nombre;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id", nullable = false)
    @EqualsAndHashCode.Include
    private Categoria categoria;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidad_medida", nullable = false)
    @EqualsAndHashCode.Include
    private UnidadMedida unidadMedida;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_bien", nullable = false)
    @EqualsAndHashCode.Include
    private TipoBien tipoBien;

    public SubCategoria(
            String nombre, Categoria categoria, TipoBien tipoBien, UnidadMedida unidadMedida) {

        validarNombre(nombre);
        validarCategoria(categoria);
        validarTipoBien(tipoBien);
        validarUnidadMedida(unidadMedida);

        this.nombre = nombre;
        this.categoria = categoria;
        this.tipoBien = tipoBien;
        this.unidadMedida = unidadMedida;
    }

    /** Cambia solo el nombre, sin tocar la clasificación del bien. */
    public void renombrar(String nombre) {
        validarNombre(nombre);
        this.nombre = nombre;
    }

    /**
     * Actualiza nombre, tipo de bien y unidad de medida desde el panel de administración. El cambio
     * de tipo no se valida acá: que la subcategoría ya tenga bienes cargados es una regla del
     * servicio, que además necesita consultar el repositorio.
     */
    public void cambiarAtributos(String nombre, TipoBien tipoBien, UnidadMedida unidadMedida) {
        validarNombre(nombre);
        validarTipoBien(tipoBien);
        validarUnidadMedida(unidadMedida);

        this.nombre = nombre;
        this.tipoBien = tipoBien;
        this.unidadMedida = unidadMedida;
    }

    private static void validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new BusinessRuleException("El nombre de la subcategoría no puede estar vacío");
        }
    }

    private static void validarCategoria(Categoria categoria) {
        if (categoria == null) {
            throw new BusinessRuleException(
                    "La subcategoría debe pertenecer a una categoría padre");
        }
    }

    private static void validarTipoBien(TipoBien tipoBien) {
        if (tipoBien == null)
            throw new BusinessRuleException("La subcategoria tiene que tener un tipo de bien");
    }

    private static void validarUnidadMedida(UnidadMedida unidadMedida) {
        if (unidadMedida == null)
            throw new BusinessRuleException("La subcategoria tiene que tener una unidad de medida");
    }

    public void validarBienSegunSubcategoria(LocalDate fechaVencimiento, Boolean usado) {
        switch (tipoBien) {
            case CON_ESTADO -> {
                if (usado == null) {
                    throw new BusinessRuleException(
                            "Se debe especificar si el bien está usado", "usado");
                }
                if (fechaVencimiento != null) {
                    throw new BusinessRuleException(
                            "Un bien con estado no debe tener fecha de vencimiento",
                            "fechaVencimiento");
                }
            }
            case PERECEDERO -> {
                if (fechaVencimiento == null) {
                    throw new BusinessRuleException(
                            "Indicá la fecha de vencimiento del bien", "fechaVencimiento");
                }
                if (fechaVencimiento.isBefore(LocalDate.now())) {
                    throw new BusinessRuleException(
                            "La fecha de vencimiento no puede ser anterior a hoy",
                            "fechaVencimiento");
                }
                if (usado != null) {
                    throw new BusinessRuleException(
                            "Un bien perecedero no maneja estado de usado/nuevo", "usado");
                }
            }
            case SIMPLE -> {
                if (fechaVencimiento != null || usado != null) {
                    throw new BusinessRuleException(
                            "Un bien simple no puede tener vencimiento ni estado",
                            fechaVencimiento != null ? "fechaVencimiento" : "usado");
                }
            }
            default -> {
                throw new BusinessRuleException("Tipo de bien incorrecto", "subCategoriaId");
            }
        }
    }
}
