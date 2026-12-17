package ar.edu.utn.frba.ddsi.autenticacion.repositories;

import ar.edu.utn.frba.ddsi.autenticacion.models.entities.RefreshToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefreshTokensRepository extends JpaRepository<RefreshToken, Long> {

    default Optional<RefreshToken> buscarPorJti(String jti) {
        if (jti == null || jti.isBlank()) {
            return Optional.empty();
        }
        return findByJti(jti);
    }

    default RefreshToken guardar(RefreshToken refreshToken) {
        return save(refreshToken);
    }

    default void eliminarPorUsuario(Long usuarioId) {
        deleteByUsuarioId(usuarioId);
    }

    Optional<RefreshToken> findByJti(String jti);

    void deleteByUsuarioId(Long usuarioId);
}
