package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "insignia")
public class Insignia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "imagen")
    private String imagen;

    @Column(name = "texto_descriptivo")
    private String textoDescriptivo;

    protected Insignia() {}

    public Insignia(String imagen, String textoDescriptivo) {
        this.imagen = imagen;
        this.textoDescriptivo = textoDescriptivo;
    }
}
