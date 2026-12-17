package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.InvalidRankingException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "ranking")
@NoArgsConstructor(force = true)
public class Ranking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "algoritmo")
    private final String algoritmo;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "ranking_id")
    private final List<ElementoRanking> entradas;

    public Ranking(String algoritmo, List<ElementoRanking> entradas) {
        this.algoritmo = algoritmo;
        this.entradas = entradas;
        this.validar();
    }

    // No valido que haya al menos una entidad porque puede haber rankings sin entidades
    private void validar() {
        if (this.algoritmo == null || this.algoritmo.isBlank()) {
            throw new InvalidRankingException("El ranking debe tener un algoritmo");
        }

        boolean hayPosicionesDuplicadas =
                this.entradas.stream()
                                .map(ElementoRanking::getPosicion)
                                .collect(java.util.stream.Collectors.toSet())
                                .size()
                        != this.entradas.size();

        if (hayPosicionesDuplicadas) {
            throw new InvalidRankingException("El ranking no puede tener posiciones duplicadas");
        }

        boolean hayEntidadesDuplicadas =
                this.entradas.stream()
                                .map(ElementoRanking::getEntidadBeneficiaria)
                                .collect(java.util.stream.Collectors.toSet())
                                .size()
                        != this.entradas.size();

        if (hayEntidadesDuplicadas) {
            throw new InvalidRankingException(
                    "El ranking no puede tener entidades beneficiarias duplicadas");
        }
    }
}
