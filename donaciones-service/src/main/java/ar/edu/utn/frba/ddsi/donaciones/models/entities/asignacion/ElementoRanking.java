package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.InvalidElementoRankingException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "elemento_ranking")
@NoArgsConstructor(force = true)
public class ElementoRanking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "necesidad_id", nullable = false)
    private final Necesidad necesidad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entidad_beneficiaria_id", nullable = false)
    private final EntidadBeneficiaria entidadBeneficiaria;

    @Column(nullable = false, name = "puntaje")
    private final double puntaje;

    @Column(nullable = false, name = "posicion")
    private final Integer posicion;

    public ElementoRanking(
            CandidatoMatchmaking candidatoMatchmaking, Integer posicion, double puntaje) {
        this.necesidad = candidatoMatchmaking.getNecesidad();
        this.entidadBeneficiaria = candidatoMatchmaking.getEntidadBeneficiaria();
        this.posicion = posicion;
        this.puntaje = puntaje;
        this.validar();
    }

    private void validar() {
        if (this.entidadBeneficiaria == null) {
            throw new InvalidElementoRankingException("La entidad beneficiaria es obligatoria");
        }

        if (this.posicion == null) {
            throw new InvalidElementoRankingException("La posición es obligatoria");
        }

        if (this.posicion <= 0) {
            throw new InvalidElementoRankingException("La posición debe ser mayor a 0");
        }

        if (puntaje < 0) {
            throw new InvalidElementoRankingException("El puntaje debe ser positivo o 0");
        }
    }
}
