package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import ar.edu.utn.frba.ddsi.donaciones.services.ports.AutenticacionPort;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.client.ResourceAccessException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ActivadorUsuariosTest {

    @Mock private AutenticacionPort autenticacionPort;

    private ActivadorUsuarios activador;
    private AtomicBoolean compensacionEjecutada;

    @BeforeEach
    void setUp() {
        activador = new ActivadorUsuarios(autenticacionPort);
        compensacionEjecutada = new AtomicBoolean(false);
    }

    private Runnable compensacion() {
        return () -> compensacionEjecutada.set(true);
    }

    @Test
    void activaCadaUsuarioCuandoTodoVaBien() {
        activador.activar(List.of(1L, 2L, 3L), compensacion());

        verify(autenticacionPort).activarUsuario(1L);
        verify(autenticacionPort).activarUsuario(2L);
        verify(autenticacionPort).activarUsuario(3L);
        assertFalse(compensacionEjecutada.get());
    }

    @Test
    void ignoraLosUsuarioAuthIdNulos() {
        activador.activar(Arrays.asList(null, 5L, null), compensacion());

        verify(autenticacionPort).activarUsuario(5L);
        verify(autenticacionPort, never()).activarUsuario(null);
        assertFalse(compensacionEjecutada.get());
    }

    @Test
    void noCompensaSiNoHayUsuariosQueActivar() {
        activador.activar(List.of(), compensacion());

        verify(autenticacionPort, never()).activarUsuario(anyLong());
        assertFalse(compensacionEjecutada.get());
    }

    @Test
    void siFallaLaActivacionPropagaElErrorYCompensa() {
        doThrow(new ResourceAccessException("auth service caido"))
                .when(autenticacionPort)
                .activarUsuario(2L);

        assertThrows(
                ResourceAccessException.class,
                () -> activador.activar(List.of(1L, 2L, 3L), compensacion()));

        assertTrue(compensacionEjecutada.get());
    }

    @Test
    void alFallarLaActivacionDaDeBajaTodasLasCuentasDelAlta() {
        doThrow(new ResourceAccessException("auth service caido"))
                .when(autenticacionPort)
                .activarUsuario(3L);

        assertThrows(
                ResourceAccessException.class,
                () -> activador.activar(List.of(1L, 2L, 3L, 4L), compensacion()));

        verify(autenticacionPort).eliminarUsuario(1L);
        verify(autenticacionPort).eliminarUsuario(2L);
        verify(autenticacionPort).eliminarUsuario(3L);
        verify(autenticacionPort).eliminarUsuario(4L);
    }

    @Test
    void siNoSePuedeRevertirUnaCuentaIgualRevierteElRestoYCompensa() {
        doThrow(new ResourceAccessException("auth service caido"))
                .when(autenticacionPort)
                .activarUsuario(2L);
        doThrow(new ResourceAccessException("no se pudo revertir"))
                .when(autenticacionPort)
                .eliminarUsuario(1L);

        assertThrows(
                ResourceAccessException.class,
                () -> activador.activar(List.of(1L, 2L), compensacion()));

        verify(autenticacionPort).eliminarUsuario(2L);
        assertTrue(compensacionEjecutada.get());
    }

    @Test
    void propagaElErrorOriginalCuandoLaCompensacionFunciona() {
        RuntimeException fallo = new ResourceAccessException("auth service caido");
        doThrow(fallo).when(autenticacionPort).activarUsuario(1L);

        RuntimeException thrown =
                assertThrows(
                        RuntimeException.class,
                        () -> activador.activar(List.of(1L), compensacion()));

        assertEquals("auth service caido", thrown.getMessage());
        verify(autenticacionPort).eliminarUsuario(1L);
    }

    @Test
    void altaPersisteAntesDeActivarYDevuelveElPerfil() {
        List<String> eventos = new ArrayList<>();
        doAnswer(
                        invocacion -> {
                            eventos.add("activacion");
                            return null;
                        })
                .when(autenticacionPort)
                .activarUsuario(1L);

        String perfil =
                activador.alta(
                        List.of(1L),
                        () -> {
                            eventos.add("persistencia");
                            return "perfil";
                        },
                        compensacion());

        assertEquals("perfil", perfil);
        assertEquals(List.of("persistencia", "activacion"), eventos);
        assertFalse(compensacionEjecutada.get());
    }

    @Test
    void altaSinCuentasDeAutenticacionSoloPersisteElPerfil() {
        String perfil = activador.alta(List.of(), () -> "perfil", compensacion());

        assertEquals("perfil", perfil);
        verify(autenticacionPort, never()).activarUsuario(anyLong());
        assertFalse(compensacionEjecutada.get());
    }

    @Test
    void siFallaLaPersistenciaDaDeBajaLasCuentasYCompensaElPerfil() {
        ResourceAccessException fallo = new ResourceAccessException("no se pudo persistir");

        ResourceAccessException thrown =
                assertThrows(
                        ResourceAccessException.class,
                        () ->
                                activador.alta(
                                        List.of(1L, 2L),
                                        () -> {
                                            throw fallo;
                                        },
                                        compensacion()));

        assertSame(fallo, thrown);
        verify(autenticacionPort).eliminarUsuario(1L);
        verify(autenticacionPort).eliminarUsuario(2L);
        assertTrue(compensacionEjecutada.get());
    }

    @Test
    void siFallaLaActivacionDaDeBajaTambienLasCuentasPendientes() {
        doThrow(new ResourceAccessException("auth service caido"))
                .when(autenticacionPort)
                .activarUsuario(3L);

        assertThrows(
                ResourceAccessException.class,
                () -> activador.alta(List.of(1L, 3L, 4L), () -> "perfil", compensacion()));

        verify(autenticacionPort).eliminarUsuario(1L);
        verify(autenticacionPort).eliminarUsuario(3L);
        verify(autenticacionPort).eliminarUsuario(4L);
        assertTrue(compensacionEjecutada.get());
    }

    @Test
    void siLaCompensacionLocalFallaSiguePropagandoElErrorOriginal() {
        IllegalArgumentException fallo = new IllegalArgumentException("perfil invalido");

        IllegalArgumentException thrown =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                activador.alta(
                                        List.of(1L),
                                        () -> {
                                            throw fallo;
                                        },
                                        () -> {
                                            throw new IllegalStateException("no se pudo compensar");
                                        }));

        assertSame(fallo, thrown);
        verify(autenticacionPort).eliminarUsuario(1L);
    }

    @Test
    void siNoSePuedeDarDeBajaUnaCuentaIgualRevierteLasDemas() {
        doThrow(new ResourceAccessException("no se pudo dar de baja"))
                .when(autenticacionPort)
                .eliminarUsuario(1L);

        assertThrows(
                ResourceAccessException.class,
                () ->
                        activador.alta(
                                List.of(1L, 2L),
                                () -> {
                                    throw new ResourceAccessException("no se pudo persistir");
                                },
                                compensacion()));

        verify(autenticacionPort).eliminarUsuario(2L);
        assertTrue(compensacionEjecutada.get());
    }
}
