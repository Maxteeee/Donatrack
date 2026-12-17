package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.DireccionMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.MedioDeContactoMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.RepresentanteMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donante.DonanteMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.MedioDeContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteRegistroDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.CrearDonanteHumanoRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.CrearDonanteJuridicoRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.DonanteDetalleDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.DireccionNoEncontradaException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.AutenticacionPort;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.GeocodingPort;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.IncentivosPort;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.client.ResourceAccessException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DonanteServiceAltaTest {

    @Mock private DonanteRepository donanteRepository;
    @Mock private DonanteMapper donanteMapper;
    @Mock private DireccionMapper direccionMapper;
    @Mock private MedioDeContactoMapper medioDeContactoMapper;
    @Mock private RepresentanteMapper representanteMapper;
    @Mock private IncentivosPort incentivosPort;
    @Mock private NotificacionesPort notificacionesPort;
    @Mock private GeocodingPort geocodingPort;
    @Mock private AutenticacionPort autenticacionPort;

    private DonanteService service;
    private DonanteDetalleDTO respuesta;

    @BeforeEach
    void setUp() {
        service =
                new DonanteService(
                        donanteRepository,
                        donanteMapper,
                        direccionMapper,
                        medioDeContactoMapper,
                        representanteMapper,
                        incentivosPort,
                        notificacionesPort,
                        geocodingPort,
                        new ActivadorUsuarios(autenticacionPort));

        when(geocodingPort.geocodificar(any()))
                .thenReturn(new GeocodingPort.Coordenadas(-34.6, -58.4));

        respuesta = mock(DonanteDetalleDTO.class);
        when(donanteMapper.toResponse(any(Donante.class))).thenReturn(respuesta);
        when(medioDeContactoMapper.toEntityList(anyList()))
                .thenReturn(
                        List.of(new MedioDeContacto("donante@example.com", TipoMedio.EMAIL, true)));
    }

    @Test
    void crearHumanoVinculaLaCuentaDeAutenticacionYLaActiva() {
        when(donanteRepository.guardar(any(Donante.class))).thenAnswer(asignarId(77L));

        DonanteDetalleDTO resultado = service.crearHumano(humano(55L));

        assertSame(respuesta, resultado);
        verify(autenticacionPort).activarUsuario(55L);
        verify(autenticacionPort, never()).eliminarUsuario(any());
        verify(notificacionesPort).sincronizarContactoDonante(any(Donante.class));
        verify(incentivosPort).notificarNuevoDonante(77L, "Ana Pérez");

        ArgumentCaptor<Donante> guardado = ArgumentCaptor.forClass(Donante.class);
        verify(donanteRepository).guardar(guardado.capture());
        assertEquals(55L, ((DonanteHumano) guardado.getValue()).getUsuarioAuthId());
    }

    @Test
    void crearHumanoSinCuentaDeAutenticacionNoTocaAutenticacion() {
        when(donanteRepository.guardar(any(Donante.class))).thenAnswer(asignarId(77L));

        DonanteDetalleDTO resultado = service.crearHumano(humano(null));

        assertSame(respuesta, resultado);
        verify(autenticacionPort, never()).activarUsuario(anyLong());
        verify(autenticacionPort, never()).eliminarUsuario(any());

        ArgumentCaptor<Donante> guardado = ArgumentCaptor.forClass(Donante.class);
        verify(donanteRepository).guardar(guardado.capture());
        assertNull(((DonanteHumano) guardado.getValue()).getUsuarioAuthId());
    }

    @Test
    void guardaLaDireccionConLasCoordenadasGeocodificadas() {
        when(donanteRepository.guardar(any(Donante.class))).thenAnswer(asignarId(77L));

        service.crearHumano(humano(55L));

        ArgumentCaptor<DireccionDTO> direccion = ArgumentCaptor.forClass(DireccionDTO.class);
        verify(direccionMapper).toEntity(direccion.capture());
        assertEquals(
                new DireccionDTO(
                        "Av. Siempre Viva", "742", "Springfield", "Buenos Aires", -34.6, -58.4),
                direccion.getValue());
    }

    @Test
    void guardaElDonanteSinCoordenadasCuandoFallaLaGeocodificacion() {
        when(donanteRepository.guardar(any(Donante.class))).thenAnswer(asignarId(77L));
        when(geocodingPort.geocodificar(any()))
                .thenThrow(new DireccionNoEncontradaException("No se pudo ubicar la dirección"));

        DonanteDetalleDTO resultado = service.crearHumano(humano(55L));

        assertSame(respuesta, resultado);
        verify(autenticacionPort).activarUsuario(55L);
        verify(notificacionesPort).sincronizarContactoDonante(any(Donante.class));
        verify(incentivosPort).notificarNuevoDonante(77L, "Ana Pérez");

        ArgumentCaptor<Donante> guardado = ArgumentCaptor.forClass(Donante.class);
        verify(donanteRepository).guardar(guardado.capture());
        assertEquals(55L, ((DonanteHumano) guardado.getValue()).getUsuarioAuthId());

        ArgumentCaptor<DireccionDTO> direccion = ArgumentCaptor.forClass(DireccionDTO.class);
        verify(direccionMapper).toEntity(direccion.capture());
        assertEquals(
                new DireccionDTO(
                        "Av. Siempre Viva", "742", "Springfield", "Buenos Aires", null, null),
                direccion.getValue());
    }

    @Test
    void siFallaLaPersistenciaNoQuedaNingunaCuentaEnAutenticacion() {
        when(donanteRepository.guardar(any(Donante.class)))
                .thenThrow(new ResourceAccessException("no se pudo persistir"));

        assertThrows(ResourceAccessException.class, () -> service.crearHumano(humano(55L)));

        verify(autenticacionPort, never()).activarUsuario(anyLong());
        verify(autenticacionPort).eliminarUsuario(55L);
        // Falló antes de asignar el id, así que no hay perfil persistido que compensar.
        verify(donanteRepository, never()).eliminar(any());
    }

    @Test
    void siFallaLaActivacionSeEliminaElPerfilYSeDaDeBajaLaCuenta() {
        when(donanteRepository.guardar(any(Donante.class))).thenAnswer(asignarId(77L));
        doThrow(new ResourceAccessException("auth service caido"))
                .when(autenticacionPort)
                .activarUsuario(55L);

        assertThrows(ResourceAccessException.class, () -> service.crearHumano(humano(55L)));

        verify(autenticacionPort).eliminarUsuario(55L);
        verify(donanteRepository).eliminar(77L);
        verify(notificacionesPort).sincronizarContactoDonante(any(Donante.class));
        verify(incentivosPort).notificarNuevoDonante(77L, "Ana Pérez");
    }

    @Test
    void crearJuridicoActivaSoloLasCuentasDeLosRepresentantes() {
        when(representanteMapper.toEntityListRegistro(anyList())).thenReturn(List.of(rep(), rep()));
        when(donanteRepository.guardar(any(Donante.class))).thenAnswer(asignarId(88L));

        DonanteDetalleDTO resultado =
                service.crearJuridico(
                        juridico(
                                List.of(
                                        new RepresentanteRegistroDTO(61L, medios()),
                                        new RepresentanteRegistroDTO(null, medios()))));

        assertSame(respuesta, resultado);
        verify(autenticacionPort).activarUsuario(61L);
        verify(autenticacionPort, never()).activarUsuario(null);
        verify(autenticacionPort, never()).eliminarUsuario(any());
    }

    @Test
    void siFallaLaActivacionDeUnRepresentanteSeRevierteElAltaCompleta() {
        when(representanteMapper.toEntityListRegistro(anyList())).thenReturn(List.of(rep(), rep()));
        when(donanteRepository.guardar(any(Donante.class))).thenAnswer(asignarId(89L));
        doThrow(new ResourceAccessException("auth service caido"))
                .when(autenticacionPort)
                .activarUsuario(62L);

        assertThrows(
                ResourceAccessException.class,
                () ->
                        service.crearJuridico(
                                juridico(
                                        List.of(
                                                new RepresentanteRegistroDTO(61L, medios()),
                                                new RepresentanteRegistroDTO(62L, medios())))));

        verify(autenticacionPort).eliminarUsuario(61L);
        verify(autenticacionPort).eliminarUsuario(62L);
        verify(donanteRepository).eliminar(89L);
    }

    private org.mockito.stubbing.Answer<Donante> asignarId(Long id) {
        return invocacion -> {
            Donante donante = invocacion.getArgument(0);
            donante.setId(id);
            return donante;
        };
    }

    private CrearDonanteHumanoRequestDTO humano(Long usuarioAuthId) {
        return new CrearDonanteHumanoRequestDTO(
                TipoDocumento.DNI,
                "30123456",
                medios(),
                "Ana",
                "Pérez",
                LocalDate.of(1990, 5, 12),
                Genero.FEMININO,
                direccion(),
                usuarioAuthId);
    }

    private CrearDonanteJuridicoRequestDTO juridico(List<RepresentanteRegistroDTO> representantes) {
        return new CrearDonanteJuridicoRequestDTO(
                TipoDocumento.CUIT,
                "30-71012345-9",
                medios(),
                "Fundación Prueba",
                "Educación",
                TipoJuridico.ONG,
                representantes,
                direccion());
    }

    private List<MedioDeContactoDTO> medios() {
        return List.of(new MedioDeContactoDTO("donante@example.com", TipoMedio.EMAIL, true));
    }

    private DireccionDTO direccion() {
        return new DireccionDTO(
                "Av. Siempre Viva", "742", "Springfield", "Buenos Aires", null, null);
    }

    private Representante rep() {
        return new Representante(
                List.of(new MedioDeContacto("rep@example.com", TipoMedio.EMAIL, true)));
    }
}
