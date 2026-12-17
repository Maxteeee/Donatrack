package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import jakarta.persistence.*;
import java.util.Comparator;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "categoria")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @OneToOne(
            fetch = FetchType.LAZY,
            cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "siguiente_categoria_id", referencedColumnName = "id")
    private Categoria siguienteCategoria;

    @OneToMany(mappedBy = "categoria", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Mision> misiones;

    protected Categoria() {}

    public Categoria(String nombre, Categoria siguienteCategoria, List<Mision> misiones) {
        this.nombre = nombre;
        this.siguienteCategoria = siguienteCategoria;
        this.misiones = misiones;
        if (misiones != null) {
            misiones.forEach(m -> m.setCategoria(this));
        }
    }

    public Boolean estaCompleta(List<ProgresoMision> misionesCompletadas) {
        return misiones.stream().allMatch(mision -> estaCompletada(mision, misionesCompletadas));
    }

    public Mision siguienteMision(List<ProgresoMision> misionesCompletadas) {
        return misiones.stream()
                .filter(mision -> !estaCompletada(mision, misionesCompletadas))
                .findFirst()
                .orElse(null);
    }

    private boolean estaCompletada(Mision mision, List<ProgresoMision> completadas) {
        return completadas.stream()
                .filter(pm -> pm.getMision().equals(mision))
                .findFirst()
                .map(pm -> mision.estaCompleta(pm.getCantidadActual()))
                .orElse(false);
    }

    public Mision obtenerSiguienteMision(Mision misionActual) {
        List<Mision> ordenadas =
                misiones.stream()
                        .sorted(
                                Comparator.comparing(
                                        Mision::getId,
                                        Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList();
        if (misionActual == null) {
            return ordenadas.isEmpty() ? null : ordenadas.get(0);
        }
        int index = ordenadas.indexOf(misionActual);
        if (index < 0 || index == ordenadas.size() - 1) {
            return null;
        }
        return ordenadas.get(index + 1);
    }

    public void actualizarMisiones(List<Mision> nuevasMisiones) {
        misiones.stream()
                .filter(m -> !nuevasMisiones.contains(m))
                .forEach(m -> m.setCategoria(null));
        misiones.clear();
        nuevasMisiones.forEach(m -> m.setCategoria(this));
        misiones.addAll(nuevasMisiones);
    }
}
