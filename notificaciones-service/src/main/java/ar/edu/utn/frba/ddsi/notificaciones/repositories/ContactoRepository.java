package ar.edu.utn.frba.ddsi.notificaciones.repositories;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactoRepository extends JpaRepository<Contacto, Long> {
    java.util.Optional<Contacto> findByImportacionClave(String clave);

    Optional<Contacto> findByDestinatarioTipoAndDestinatarioId(TipoDestinatario tipo, Long id);
}
