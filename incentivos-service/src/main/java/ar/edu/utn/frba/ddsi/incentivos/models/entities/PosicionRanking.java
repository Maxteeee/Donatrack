package ar.edu.utn.frba.ddsi.incentivos.models.entities;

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
import lombok.Setter;

@Entity
@Table(name = "posicion_ranking")
@Getter
@Setter
@NoArgsConstructor
public class PosicionRanking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "puesto", nullable = false)
    private int puesto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perfil_id", nullable = false)
    private Perfil perfil;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "misiones_completadas", nullable = false)
    private int misionesCompletadas;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ranking_id", nullable = false)
    private RankingMensual rankingMensual;

    public PosicionRanking(int puesto, Perfil perfil, String nombre, int misionesCompletadas) {
        this.puesto = puesto;
        this.perfil = perfil;
        this.nombre = nombre;
        this.misionesCompletadas = misionesCompletadas;
    }
}
