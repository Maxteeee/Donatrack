package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoMedio;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "donante")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo")
public abstract class Donante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "donante_id")
    @Setter(AccessLevel.NONE)
    private List<MedioDeContacto> mediosDeContacto;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento", nullable = false)
    private TipoDocumento tipoDocumento;

    @Column(nullable = false, name = "documento")
    private String documento;

    @Column(name = "ultima_interaccion")
    private LocalDate ultimaInteraccion;

    @OneToMany
    @JoinColumn(name = "donante_id")
    private List<DonacionCargada> donacionesCargadas;

    public Donante(
            List<MedioDeContacto> mediosDeContacto, TipoDocumento tipoDocumento, String documento) {

        if (tipoDocumento == null) {
            throw new BusinessRuleException("El donante debe tener un tipo de documento");
        }
        if (documento == null || documento.isBlank()) {
            throw new BusinessRuleException("El donante debe tener documento");
        }
        if (mediosDeContacto == null || mediosDeContacto.isEmpty()) {
            throw new BusinessRuleException("Debe tener al menos un medio de contacto");
        }

        long defaultCount = mediosDeContacto.stream().filter(MedioDeContacto::isEsDefault).count();
        if (defaultCount != 1) {
            throw new BusinessRuleException(
                    "Debe haber exactamente un medio de contacto por defecto");
        }

        this.mediosDeContacto = new ArrayList<>(mediosDeContacto);
        this.tipoDocumento = tipoDocumento;
        this.documento = documento;
        this.donacionesCargadas = new ArrayList<>();
        this.ultimaInteraccion = LocalDate.now();
    }

    public void interactuar() {
        this.ultimaInteraccion = LocalDate.now();
    }

    public abstract String nombre();

    public Optional<MedioDeContacto> medioDeContactoConId(Long id) {
        return mediosDeContacto.stream().filter(m -> Objects.equals(m.getId(), id)).findFirst();
    }

    public MedioDeContacto getMedioDefault() {
        return mediosDeContacto.stream()
                .filter(MedioDeContacto::isEsDefault)
                .findFirst()
                .orElseThrow(
                        () ->
                                new BusinessRuleException(
                                        "No hay medio de contacto por defecto configurado"));
    }

    public void agregarDonacion(DonacionCargada donacionCargada) {
        donacionesCargadas.add(donacionCargada);
    }

    // Validacion usada para el PUT
    public void actualizarMedios(List<MedioDeContacto> mediosDeContacto) {

        if (mediosDeContacto == null || mediosDeContacto.isEmpty()) {
            throw new BusinessRuleException("Debe tener al menos un medio");
        }

        long defaultCount = mediosDeContacto.stream().filter(MedioDeContacto::isEsDefault).count();
        if (defaultCount != 1) {
            throw new BusinessRuleException(
                    "Debe haber exactamente un medio de contacto por defecto");
        }

        this.mediosDeContacto = new ArrayList<>(mediosDeContacto);
    }

    // Validacion para agregar medioContacto
    public void agregarMedioDeContacto(MedioDeContacto medio, boolean setAsDefault) {
        if (medio == null) {
            throw new BusinessRuleException("El medio de contacto no puede ser nulo");
        }

        boolean yaExiste =
                this.mediosDeContacto.stream()
                        .anyMatch(
                                m ->
                                        Objects.equals(m.getTipo(), medio.getTipo())
                                                && Objects.equals(m.getValor(), medio.getValor()));

        if (yaExiste) {
            throw new BusinessRuleException(
                    "Ya existe un medio de contacto con el mismo tipo y valor");
        }

        if (setAsDefault) {
            this.mediosDeContacto.forEach(m -> m.setEsDefault(false));
            medio.setEsDefault(true);
        }

        this.mediosDeContacto.add(medio);
    }

    public void actualizarMedioDeContacto(Long medioId, TipoMedio nuevoTipo, String nuevoValor) {
        if (nuevoValor == null || nuevoValor.isBlank()) {
            throw new BusinessRuleException("El valor del medio de contacto no puede estar vacío");
        }
        if (nuevoTipo == null) {
            throw new BusinessRuleException("El tipo del medio de contacto es obligatorio");
        }

        MedioDeContacto medioAEditar =
                this.medioDeContactoConId(medioId)
                        .orElseThrow(
                                () ->
                                        new BusinessRuleException(
                                                "El medio de contacto a actualizar no pertenece al donante"));

        boolean yaExisteDuplicado =
                this.mediosDeContacto.stream()
                        .anyMatch(
                                m ->
                                        !m.getId().equals(medioId)
                                                && Objects.equals(m.getTipo(), nuevoTipo)
                                                && Objects.equals(m.getValor(), nuevoValor));

        if (yaExisteDuplicado) {
            throw new BusinessRuleException(
                    "Ya existe otro medio de contacto con el mismo tipo y valor");
        }

        medioAEditar.setTipo(nuevoTipo);
        medioAEditar.setValor(nuevoValor);
    }

    public void setMedioDefault(Long medioId) {
        MedioDeContacto nuevoDefault =
                this.medioDeContactoConId(medioId)
                        .orElseThrow(
                                () ->
                                        new BusinessRuleException(
                                                "El medio de contacto no pertenece al donante"));

        this.mediosDeContacto.forEach(m -> m.setEsDefault(false));
        nuevoDefault.setEsDefault(true);
    }

    // Validacion para eliminar medio
    public void eliminarMedioDeContacto(MedioDeContacto medio) {

        if (medio == null) {
            throw new BusinessRuleException("El medio de contacto no puede ser nulo");
        }

        if (!this.mediosDeContacto.contains(medio)) {
            throw new BusinessRuleException("El medio de contacto no existe");
        }

        if (this.mediosDeContacto.size() == 1) {
            throw new BusinessRuleException("El donante debe tener al menos un medio de contacto");
        }

        if (medio.isEsDefault()) {
            throw new BusinessRuleException(
                    "No se puede eliminar el medio de contacto por defecto, cambie el default antes");
        }

        this.mediosDeContacto.remove(medio);
    }
}
