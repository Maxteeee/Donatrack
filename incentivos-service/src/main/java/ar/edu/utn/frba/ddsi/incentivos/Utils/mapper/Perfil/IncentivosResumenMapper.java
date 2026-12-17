package ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Perfil;

import ar.edu.utn.frba.ddsi.incentivos.dto.responses.*;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.*;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.EstadoMision;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class IncentivosResumenMapper {

    public IncentivosResumenResponseDTO toResponseDTO(
            Perfil perfil,
            List<Mision> catalogoMisiones,
            List<Insignia> catalogoInsignias,
            Categoria primeraCategoria) {
        Map<Long, ProgresoMision> progresos = new HashMap<>();
        Map<Long, ProgresoMision> ganadas = new HashMap<>();
        for (ProgresoMision progreso : perfil.getProgresosMisiones()) {
            progresos.putIfAbsent(progreso.getMision().getId(), progreso);
            if (progreso.estaCompleta() && progreso.getMision().getInsignia() != null) {
                ganadas.putIfAbsent(progreso.getMision().getInsignia().getId(), progreso);
            }
        }

        // Las categorías siguen el recorrido del dominio; las misiones usan ID ascendente.
        Map<Long, Integer> ordenCategorias = new HashMap<>();
        Categoria categoria = primeraCategoria;
        while (categoria != null && !ordenCategorias.containsKey(categoria.getId())) {
            ordenCategorias.put(categoria.getId(), ordenCategorias.size());
            categoria = categoria.getSiguienteCategoria();
        }
        Comparator<Mision> secuencia =
                Comparator.comparingInt(
                                (Mision m) ->
                                        ordenCategorias.getOrDefault(
                                                categoriaId(m), Integer.MAX_VALUE))
                        .thenComparing(
                                this::categoriaId, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Mision::getId);
        List<MisionProgresoResponseDTO> misiones =
                catalogoMisiones.stream()
                        .sorted(
                                Comparator.comparingInt(
                                                (Mision m) -> prioridad(progresos.get(m.getId())))
                                        .thenComparing(secuencia))
                        .map(m -> toMisionDTO(m, progresos.get(m.getId())))
                        .toList();

        List<InsigniaProgresoResponseDTO> insignias =
                catalogoInsignias.stream()
                        .sorted(Comparator.comparing(Insignia::getId))
                        .map(
                                i -> {
                                    ProgresoMision obtencion = ganadas.get(i.getId());
                                    return new InsigniaProgresoResponseDTO(
                                            i.getId(),
                                            i.getImagen(),
                                            i.getTextoDescriptivo(),
                                            obtencion != null,
                                            obtencion == null
                                                    ? null
                                                    : obtencion.getFechaCompletada());
                                })
                        .toList();
        int cantidadGanadas =
                (int) insignias.stream().filter(InsigniaProgresoResponseDTO::ganada).count();
        return new IncentivosResumenResponseDTO(
                perfil.getCategoria() == null ? null : perfil.getCategoria().getNombre(),
                cantidadGanadas,
                insignias.size(),
                misiones,
                insignias);
    }

    private int prioridad(ProgresoMision progreso) {
        return progreso == null ? 2 : progreso.estaCompleta() ? 1 : 0;
    }

    private Long categoriaId(Mision mision) {
        return mision.getCategoria() == null ? null : mision.getCategoria().getId();
    }

    private MisionProgresoResponseDTO toMisionDTO(Mision mision, ProgresoMision progreso) {
        return new MisionProgresoResponseDTO(
                mision.getId(),
                mision.getNombre(),
                mision.getDescripcion(),
                mision.getInsignia() == null ? null : mision.getInsignia().getTextoDescriptivo(),
                progreso == null ? 0 : progreso.getCantidadActual(),
                mision.getCantidadObjetivo(),
                progreso == null ? EstadoMision.PENDIENTE : progreso.getEstado(),
                progreso == null);
    }
}
