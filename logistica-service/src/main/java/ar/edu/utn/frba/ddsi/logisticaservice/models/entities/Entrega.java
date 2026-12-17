package ar.edu.utn.frba.ddsi.logisticaservice.models.entities;

import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.BusinessRuleException;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity("entregas")
public class Entrega {

    @Id private Long id;
    private String camionId; // Se mantiene String por acoplamiento con Camion.id (externo)
    private EntidadBeneficiaria entidad;
    private EstadoEntrega estado;
    private List<Donacion> donaciones;
    private List<String> fotos = new ArrayList<>();

    public Entrega(EntidadBeneficiaria entidad, List<Donacion> donaciones) {
        if (entidad == null) {
            throw new BusinessRuleException(
                    "La entrega debe tener una entidad beneficiaria de destino");
        }
        if (donaciones == null || donaciones.isEmpty()) {
            throw new BusinessRuleException("La entrega debe contener al menos una donación");
        }

        this.entidad = entidad;
        this.donaciones = new ArrayList<>(donaciones);
        this.estado = EstadoEntrega.PENDIENTE;
    }

    public void agregarFoto(String url) {
        this.fotos.add(url);
    }

    public void iniciarTraslado() {
        validarInicioTraslado();
        this.estado = EstadoEntrega.EN_TRASLADO;
    }

    public void validarInicioTraslado() {
        if (this.estado != EstadoEntrega.PLANIFICADA) {
            throw new BusinessRuleException(
                    "Solo se pueden iniciar traslados de entregas PLANIFICADAS");
        }
    }

    public void marcarComoEntregada() {
        if (this.estado != EstadoEntrega.EN_TRASLADO) {
            throw new BusinessRuleException(
                    "La entrega debe estar EN_TRASLADO para poder entregarse");
        }
        this.estado = EstadoEntrega.ENTREGADA;
    }

    public void marcarComoNoRecibida() {
        if (this.estado != EstadoEntrega.EN_TRASLADO) {
            throw new BusinessRuleException(
                    "La entrega debe estar EN_TRASLADO para reportar que no fue recibida");
        }
        this.estado = EstadoEntrega.NO_RECIBIDA;
    }

    public void volverAPendiente() {
        if (this.estado != EstadoEntrega.NO_RECIBIDA) {
            throw new BusinessRuleException(
                    "Solo se pueden reintegrar a PENDIENTE las entregas NO_RECIBIDAS");
        }

        this.estado = EstadoEntrega.PENDIENTE;
        this.camionId = null;
    }
}
