package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor
@Entity
@Table(name = "categoria")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @EqualsAndHashCode.Include
    @Column(nullable = false, name = "nombre")
    private String nombre;

    public Categoria(String nombre) {
        validarNombre(nombre);
        this.nombre = nombre;
    }

    /**
     * Renombra la categoría desde el panel de administración. Pasa por la misma validación que el
     * constructor para no dejar el catálogo con nombres vacíos.
     */
    public void renombrar(String nombre) {
        validarNombre(nombre);
        this.nombre = nombre;
    }

    private static void validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank())
            throw new IllegalArgumentException("El nombre de la categoría es obligatorio.");
    }
}
