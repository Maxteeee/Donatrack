package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.DireccionMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.MedioDeContactoMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.RepresentanteMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria.EntidadBeneficiariaMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria.EntidadBeneficiariaNecesidadesMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.MedioDeContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteRegistroDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.CrearEntidadBeneficiariaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.EntidadBeneficiariaDetalleDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.MedioDeContacto;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Representante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoEntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoMedio;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.AutenticacionPort;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.GeocodingPort;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import java.util.List;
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
class EntidadBeneficiariaAltaTest {

    @Mock private EntidadBeneficiariaRepository repository;
    @Mock private EntidadBeneficiariaMapper mapper;
    @Mock private DireccionMapper direccionMapper;
    @Mock private MedioDeContactoMapper medioDeContactoMapper;
    @Mock private RepresentanteMapper representanteMapper;
    @Mock private NotificacionesPort notificacionesPort;
    @Mock private DonacionSegmentadaRepository donacionSegmentadaRepository;
    @Mock private GeocodingPort geocodingPort;
    @Mock private AutenticacionPort autenticacionPort;

    private EntidadBeneficiariaService service;
    private EntidadBeneficiariaDetalleDTO respuesta;

    @BeforeEach
    void setUp() {
        service =
                new EntidadBeneficiariaService(
                        repository,
                        mapper,
                        direccionMapper,
                        medioDeContactoMapper,
                        representanteMapper,
                        notificacionesPort,
                        donacionSegmentadaRepository,
                        new EntidadBeneficiariaNecesidadesMapper(),
                        geocodingPort,
                        new ActivadorUsuarios(autenticacionPort));

        when(geocodingPort.geocodificar(any()))
                .thenReturn(new GeocodingPort.Coordenadas(-34.6, -58.4));
        respuesta =
                new EntidadBeneficiariaDetalleDTO(
                        5L,
                        "Comedor Prueba",
                        null,
                        null,
                        List.of(),
                        TipoEntidadBeneficiaria.COMEDOR,
                        List.of());
        when(mapper.toResponse(any(EntidadBeneficiaria.class))).thenReturn(respuesta);
    }

    @Test
    void crearVinculaLaCuentaDelRepresentanteYLaActiva() {
        when(mapper.toEntity(any(CrearEntidadBeneficiariaRequestDTO.class))).thenReturn(entidad());
        when(repository.guardar(any(EntidadBeneficiaria.class))).thenAnswer(asignarId(5L));

        EntidadBeneficiariaDetalleDTO resultado = service.crear(request(44L));

        assertSame(respuesta, resultado);
        verify(autenticacionPort).activarUsuario(44L);
        verify(autenticacionPort, never()).eliminarUsuario(any());
        verify(notificacionesPort)
                .sincronizarContactoEntidadBeneficiaria(any(EntidadBeneficiaria.class));
    }

    @Test
    void siFallaLaPersistenciaNoQuedaNingunaCuentaEnAutenticacion() {
        when(mapper.toEntity(any(CrearEntidadBeneficiariaRequestDTO.class))).thenReturn(entidad());
        when(repository.guardar(any(EntidadBeneficiaria.class)))
                .thenThrow(new ResourceAccessException("no se pudo persistir"));

        assertThrows(ResourceAccessException.class, () -> service.crear(request(44L)));

        verify(autenticacionPort, never()).activarUsuario(anyLong());
        verify(autenticacionPort).eliminarUsuario(44L);
        // Falló antes de asignar el id, así que no hay entidad persistida que compensar.
        verify(repository, never()).eliminar(any());
    }

    @Test
    void siFallaLaActivacionSeEliminaLaEntidadYSeDaDeBajaLaCuenta() {
        when(mapper.toEntity(any(CrearEntidadBeneficiariaRequestDTO.class))).thenReturn(entidad());
        when(repository.guardar(any(EntidadBeneficiaria.class))).thenAnswer(asignarId(5L));
        doThrow(new ResourceAccessException("auth service caido"))
                .when(autenticacionPort)
                .activarUsuario(44L);

        assertThrows(ResourceAccessException.class, () -> service.crear(request(44L)));

        verify(autenticacionPort).eliminarUsuario(44L);
        verify(repository).eliminar(5L);
    }

    private org.mockito.stubbing.Answer<EntidadBeneficiaria> asignarId(Long id) {
        return invocacion -> {
            EntidadBeneficiaria entidad = invocacion.getArgument(0);
            entidad.setId(id);
            return entidad;
        };
    }

    private CrearEntidadBeneficiariaRequestDTO request(Long usuarioAuthId) {
        return new CrearEntidadBeneficiariaRequestDTO(
                "Comedor Prueba",
                new DireccionDTO(
                        "Av. Siempre Viva", "742", "Springfield", "Buenos Aires", null, null),
                new MedioDeContactoDTO("comedor@example.com", TipoMedio.EMAIL, true),
                List.of(new RepresentanteRegistroDTO(usuarioAuthId, medios())),
                TipoEntidadBeneficiaria.COMEDOR);
    }

    private EntidadBeneficiaria entidad() {
        return new EntidadBeneficiaria(
                "Comedor Prueba",
                null,
                null,
                List.of(
                        new Representante(
                                List.of(
                                        new MedioDeContacto(
                                                "rep@example.com", TipoMedio.EMAIL, true)))),
                TipoEntidadBeneficiaria.COMEDOR);
    }

    private List<MedioDeContactoDTO> medios() {
        return List.of(new MedioDeContactoDTO("rep@example.com", TipoMedio.EMAIL, true));
    }
}
