package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.DonacionDonanteResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionCargada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EnTraslado;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DonacionSegmentadaServiceConsultaTest {

    @Mock private DonacionSegmentadaRepository repository;

    @Mock
    private ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.EventoDonacionMapper eventoMapper;

    @Mock
    private ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.CambioEstadoMapper cambioMapper;

    @Mock
    private ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.DonacionSegmentadaMapper
            segmentoMapper;

    @Mock
    private ar.edu.utn.frba.ddsi.donaciones.repositories.PropuestasRepository propuestasRepository;

    @Mock
    private ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadesRepository
            necesidadesRepository;

    @Mock
    private ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository
            entidadRepository;

    @Mock
    private ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort notificacionesPort;

    @Mock private ar.edu.utn.frba.ddsi.donaciones.services.ports.IncentivosPort incentivosPort;

    @Mock
    private ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.DonacionAsignadaMapper
            asignadaMapper;

    @InjectMocks private DonacionSegmentadaService service;

    @Test
    void detallesMapaConsultaLoteUnicoYDevuelveBienesSinDatosDelDonante() {
        var donacion = new DonacionSegmentada();
        var bien = new ar.edu.utn.frba.ddsi.donaciones.models.entities.Bien();
        bien.setNombre("Arroz");
        bien.setDescripcion("Integral");
        bien.setCantidad(2.5);
        var subcategoria = new SubCategoria();
        subcategoria.setUnidadMedida(
                ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida.KILOGRAMOS);
        donacion.setId(10L);
        donacion.setBienes(List.of(bien));
        donacion.setSubCategoria(subcategoria);
        when(repository.buscarParaMapa(List.of(10L, 11L))).thenReturn(List.of(donacion));
        var respuesta = service.detallesMapa(List.of(10L, 11L, 10L));
        assertEquals(1, respuesta.size());
        assertEquals(10L, respuesta.getFirst().id());
        assertEquals("Arroz", respuesta.getFirst().bienes().getFirst().nombre());
        assertEquals(2.5, respuesta.getFirst().bienes().getFirst().cantidad());
        assertEquals("KILOGRAMOS", respuesta.getFirst().bienes().getFirst().unidad());
        verify(repository).buscarParaMapa(List.of(10L, 11L));
    }

    @Test
    void listaCadaSegmentoConDatosDeOrigenYDestinoOpcional() {
        DonacionCargada origen = mock(DonacionCargada.class);
        SubCategoria subcategoria = mock(SubCategoria.class);
        Categoria categoria = mock(Categoria.class);
        EntidadBeneficiaria entidad = mock(EntidadBeneficiaria.class);
        DonacionSegmentada asignada = mock(DonacionSegmentada.class);
        DonacionSegmentada sinAsignar = mock(DonacionSegmentada.class);
        LocalDate fecha = LocalDate.of(2026, 7, 2);

        when(repository.findByDonanteIdOrderByFechaDescIdDesc(1L))
                .thenReturn(List.of(asignada, sinAsignar));
        when(asignada.getId()).thenReturn(10L);
        when(asignada.getDonacionOrigen()).thenReturn(origen);
        when(asignada.getSubCategoria()).thenReturn(subcategoria);
        when(asignada.getEstadoActual()).thenReturn(new EnTraslado());
        when(asignada.getEntidadAsignada()).thenReturn(entidad);
        when(asignada.getFecha()).thenReturn(fecha);
        when(sinAsignar.getId()).thenReturn(11L);
        when(sinAsignar.getDonacionOrigen()).thenReturn(origen);
        when(sinAsignar.getSubCategoria()).thenReturn(subcategoria);
        when(sinAsignar.getEstadoActual()).thenReturn(new EnTraslado());
        when(sinAsignar.getFecha()).thenReturn(fecha);
        when(origen.getDescripcion()).thenReturn("Abrigos");
        when(subcategoria.getCategoria()).thenReturn(categoria);
        when(categoria.getNombre()).thenReturn("Ropa");
        when(entidad.getRazonSocial()).thenReturn("Fundación Sur");

        List<DonacionDonanteResponseDTO> resultado = service.listarPorDonante(1L);

        assertEquals(2, resultado.size());
        assertEquals(
                new DonacionDonanteResponseDTO(
                        10L, "Abrigos", "Ropa", "EnTraslado", "Fundación Sur", fecha),
                resultado.get(0));
        assertNull(resultado.get(1).entidadDestino());
        verify(repository).findByDonanteIdOrderByFechaDescIdDesc(1L);
    }
}
