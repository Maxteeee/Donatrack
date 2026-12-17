package ar.edu.utn.frba.ddsi.autenticacion.models.entities;

import ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.EstadoUsuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.Permiso;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.RolUsuario;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "usuario")
public class Usuario {

    @Column(name = "importacion_clave", unique = true, length = 100)
    private String importacionClave;

    @Column(name = "importacion_huella", length = 64)
    private String importacionHuella;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "contrasena_hasheada", nullable = false)
    private String contrasenaHasheada;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol", nullable = false)
    private RolUsuario rol;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "usuario_permiso", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "permiso", nullable = false)
    @Enumerated(EnumType.STRING)
    private List<Permiso> permisos = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoUsuario estado;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    public Usuario(String email, String contrasenaHasheada, RolUsuario rol, EstadoUsuario estado) {
        if (email == null || email.isBlank()) {
            throw new BusinessRuleException("El email del usuario es obligatorio");
        }
        if (contrasenaHasheada == null || contrasenaHasheada.isBlank()) {
            throw new BusinessRuleException("La contrasena del usuario es obligatoria");
        }
        if (rol == null) {
            throw new BusinessRuleException("El rol del usuario es obligatorio");
        }

        this.email = email.trim().toLowerCase();
        this.contrasenaHasheada = contrasenaHasheada;
        this.rol = rol;
        this.estado = estado == null ? EstadoUsuario.PENDIENTE : estado;
        this.creadoEn = Instant.now();
    }

    public void agregarPermiso(Permiso permiso) {
        if (permiso == null || this.permisos.contains(permiso)) {
            return;
        }
        this.permisos.add(permiso);
    }

    public void cambiarContrasena(String nuevaContrasenaHasheada) {
        if (nuevaContrasenaHasheada == null || nuevaContrasenaHasheada.isBlank()) {
            throw new BusinessRuleException("La contrasena del usuario es obligatoria");
        }
        this.contrasenaHasheada = nuevaContrasenaHasheada;
    }

    public void activar() {
        this.estado = EstadoUsuario.ACTIVO;
    }

    public boolean estaActivo() {
        return this.estado == EstadoUsuario.ACTIVO;
    }

    public boolean tienePermiso(Permiso permiso) {
        return this.permisos.contains(permiso);
    }
}
