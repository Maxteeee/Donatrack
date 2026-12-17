package ar.edu.utn.frba.ddsi.autenticacion.repositories;

import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.EstadoUsuario;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuariosRepository extends JpaRepository<Usuario, Long> {

    /** Proyección para validar idempotencia sin cargar los permisos de cada usuario. */
    interface CuentaImportada {
        Long getId();

        String getClave();

        String getHuella();

        String getContrasenaHasheada();
    }

    @Query(
            "select u.id as id, u.importacionClave as clave, u.importacionHuella as huella, u.contrasenaHasheada as contrasenaHasheada from Usuario u where u.importacionClave in :claves")
    List<CuentaImportada> buscarCuentasImportadas(@Param("claves") Collection<String> claves);

    @Query("select lower(u.email) from Usuario u where lower(u.email) in :emails")
    List<String> buscarEmailsOcupados(@Param("emails") Collection<String> emails);

    Optional<Usuario> findByImportacionClave(String clave);

    Optional<Usuario> findByEmailIgnoreCase(String email);

    List<Usuario> findByEstadoAndCreadoEnBefore(EstadoUsuario estado, Instant limite);

    List<Usuario> findByEstadoAndCreadoEnBeforeAndImportacionClaveIsNull(
            EstadoUsuario estado, Instant limite);

    default Optional<Usuario> buscarPorId(Long id) {
        return findById(id);
    }

    default Optional<Usuario> buscarPorEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return findByEmailIgnoreCase(email.trim());
    }

    default List<Usuario> buscarPendientesVencidos(EstadoUsuario estado, Instant limite) {
        return findByEstadoAndCreadoEnBeforeAndImportacionClaveIsNull(estado, limite);
    }

    default boolean existeConEmail(String email) {
        return buscarPorEmail(email).isPresent();
    }

    default Usuario guardar(Usuario usuario) {
        return save(usuario);
    }

    default void eliminar(Long id) {
        deleteById(id);
    }
}
