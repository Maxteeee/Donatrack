package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Table(name = "ranking_mensual")
@Entity
@Getter
@Setter
@NoArgsConstructor
public class RankingMensual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "periodo", nullable = false, unique = true)
    private YearMonth periodo;

    @Column(name = "fechaGeneracion", nullable = false)
    private LocalDate fechaGeneracion;

    @OneToMany(mappedBy = "rankingMensual", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PosicionRanking> posicionesDelRanking;

    public RankingMensual(
            YearMonth periodo,
            LocalDate fechaGeneracion,
            List<PosicionRanking> posicionesDelRanking) {
        this.periodo = periodo;
        this.fechaGeneracion = fechaGeneracion;
        this.posicionesDelRanking = posicionesDelRanking;
        posicionesDelRanking.forEach(p -> p.setRankingMensual(this));
    }

    public void agregarPosiciones(List<PosicionRanking> nuevasPosiciones) {
        // podria tener logica que valide que no haya puestos repetidos
        this.posicionesDelRanking = nuevasPosiciones;
    }

    public List<PosicionRanking> obtenerTop3() {
        return this.posicionesDelRanking.stream().filter(p -> p.getPuesto() <= 3).toList();
    }
}
