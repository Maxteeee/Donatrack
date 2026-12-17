package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.InvalidPropuestaMatchmakingException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "propuesta_matchmaking")
@NoArgsConstructor(force = true)
public class PropuestaMatchmaking {

    @Getter
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Getter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donacion_segmentada_id", nullable = false, unique = true)
    private final DonacionSegmentada donacionSegmentada;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "propuesta_id")
    private List<Coincidencia> coincidencias;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "propuesta_id")
    private List<Ranking> rankings;

    @Getter
    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoPropuesta estado;

    public PropuestaMatchmaking(
            DonacionSegmentada donacionSegmentada,
            List<Coincidencia> coincidencias,
            List<Ranking> rankings) {
        this.validar(donacionSegmentada, coincidencias, rankings);
        this.donacionSegmentada = donacionSegmentada;
        this.coincidencias = coincidencias;
        this.rankings = rankings;
        this.estado = EstadoPropuesta.VALIDA;
    }

    private void validar(
            DonacionSegmentada donacionSegmentada,
            List<Coincidencia> coincidencias,
            List<Ranking> rankings) {
        if (coincidencias == null) {
            throw new InvalidPropuestaMatchmakingException(
                    "La propuesta debe tener una entidad beneficiaria");
        }

        if (donacionSegmentada == null) {
            throw new InvalidPropuestaMatchmakingException("La donación segmentada es obligatoria");
        }

        if (rankings == null || rankings.isEmpty()) {
            throw new InvalidPropuestaMatchmakingException(
                    "La propuesta debe tener al menos un ranking");
        }
    }

    // Actualiza la propuesta existente con el resultado nuevo del algoritmo.
    // Reutiliza la entidad persistida para que JPA haga UPDATE en vez de INSERT
    // y orphanRemoval elimine las coincidencias/rankings viejos.
    public void actualizar(List<Coincidencia> nuevasCoincidencias, List<Ranking> nuevosRankings) {
        if (nuevasCoincidencias == null || nuevosRankings == null || nuevosRankings.isEmpty()) {
            throw new InvalidPropuestaMatchmakingException(
                    "La propuesta actualizada debe tener coincidencias y rankings");
        }
        if (this.coincidencias == null) {
            this.coincidencias = new ArrayList<>();
        }
        if (this.rankings == null) {
            this.rankings = new ArrayList<>();
        }
        this.coincidencias.clear();
        this.coincidencias.addAll(nuevasCoincidencias);
        this.rankings.clear();
        this.rankings.addAll(nuevosRankings);
        this.estado = EstadoPropuesta.VALIDA;
    }

    // Cambios de estado
    public void invalidar() {
        this.estado = EstadoPropuesta.INVALIDA;
    }

    public void usar() {
        if (this.estado != EstadoPropuesta.VALIDA) {
            throw new BusinessRuleException("Solo se pueden usar propuestas validas");
        }
        this.estado = EstadoPropuesta.FINALIZADA;
    }

    public boolean esValida() {
        return this.estado == EstadoPropuesta.VALIDA;
    }

    // Se puede hacer mejor
    public boolean involucraNecesidad(Necesidad necesidad) {
        return rankings.stream()
                .flatMap(ranking -> ranking.getEntradas().stream())
                .map(ElementoRanking::getEntidadBeneficiaria)
                .anyMatch(entidad -> entidad.tieneNecesidad(necesidad));
    }

    public List<Ranking> getRankings() {
        if (this.estado == EstadoPropuesta.INVALIDA) {
            return List.of();
        }
        return rankings;
    }

    public List<Coincidencia> getCoincidencias() {
        if (this.estado == EstadoPropuesta.INVALIDA) {
            return List.of();
        }
        return coincidencias;
    }

    public boolean esUsada() {
        return this.estado == EstadoPropuesta.FINALIZADA;
    }
}
