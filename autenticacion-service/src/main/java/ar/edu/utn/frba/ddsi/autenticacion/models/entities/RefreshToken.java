package ar.edu.utn.frba.ddsi.autenticacion.models.entities;

import ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "refresh_token")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "jti", nullable = false, unique = true)
    private String jti;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    @Column(name = "revocado", nullable = false)
    private boolean revocado;

    public RefreshToken(String jti, Long usuarioId, Instant expiraEn, Instant creadoEn) {
        if (jti == null || jti.isBlank()) {
            throw new BusinessRuleException("El jti del refresh token es obligatorio");
        }
        if (usuarioId == null) {
            throw new BusinessRuleException("El refresh token debe pertenecer a un usuario");
        }

        this.jti = jti;
        this.usuarioId = usuarioId;
        this.expiraEn = expiraEn;
        this.creadoEn = creadoEn;
        this.revocado = false;
    }

    public void revocar() {
        this.revocado = true;
    }

    public boolean revocado() {
        return this.revocado;
    }

    public boolean vencido(Instant ahora) {
        return this.expiraEn.isBefore(ahora);
    }
}
