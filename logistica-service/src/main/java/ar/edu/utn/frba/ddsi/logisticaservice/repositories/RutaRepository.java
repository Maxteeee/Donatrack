package ar.edu.utn.frba.ddsi.logisticaservice.repositories;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ruta;
import java.util.List;
import java.util.Optional;

public interface RutaRepository {
    Ruta guardar(Ruta ruta);

    Optional<Ruta> buscarPorId(String id);

    List<Ruta> obtenerTodas();

    void eliminarPorId(String id);

    List<Ruta> obtenerPorCamionId(String camionId);
}
