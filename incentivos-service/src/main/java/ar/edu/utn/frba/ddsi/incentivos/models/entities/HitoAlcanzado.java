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
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "hito_alcanzado")
@Setter
@Getter
@NoArgsConstructor
public class HitoAlcanzado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perfil_id", nullable = false)
    private Perfil perfil;

    @Column(name = "donante_nombre", nullable = false)
    private String donanteNombre;

    @Column(name = "nombre_hito", nullable = false)
    private String nombreHito;

    @Column(name = "descripcion", nullable = false)
    private String descripcion;

    @Column(name = "fecha_obtencion", nullable = false)
    private LocalDate fechaObtencion;

    @Column(name = "fue_difundido", nullable = false)
    private boolean fueDifundido;

    public HitoAlcanzado(
            Perfil perfil, String donanteNombre, String nombreHito, String descripcion) {
        this.perfil = perfil;
        this.donanteNombre = donanteNombre;
        this.nombreHito = nombreHito;
        this.descripcion = descripcion;
        this.fechaObtencion = LocalDate.now();
        this.fueDifundido = false;
    }

    public void marcarComoDifundido() {
        this.fueDifundido = true;
    }
}
