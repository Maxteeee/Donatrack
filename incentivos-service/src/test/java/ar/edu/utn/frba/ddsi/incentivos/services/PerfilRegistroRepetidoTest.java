package ar.edu.utn.frba.ddsi.incentivos.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Bien.BienMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Donacion.DonacionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Mision.ProgresoMisionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Perfil.PerfilMapper;
import ar.edu.utn.frba.ddsi.incentivos.dto.BienDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.RegistrarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.*;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.DonacionesExitosas;
import ar.edu.utn.frba.ddsi.incentivos.repositories.PerfilRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.ports.NotificacionesPort;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** El aviso de donación registrada puede llegar dos veces (outbox con entrega al menos una vez). */
class PerfilRegistroRepetidoTest {

    private final LocalDate fecha = LocalDate.of(2026, 11, 23);
    private Perfil perfil;
    private PerfilService service;

    @BeforeEach
    void setUp() {
        Mision mision =
                new Mision(
                        "Primera",
                        "Dos entregas",
                        2,
                        new Insignia("primera.svg", "Primer logro"),
                        new DonacionesExitosas(2));
        perfil =
                new Perfil(
                        1L, new Categoria("Bronce", null, new ArrayList<>(List.of(mision))), "Ana");

        PerfilRepository repository = mock(PerfilRepository.class);
        when(repository.findByDonanteId(1L)).thenReturn(Optional.of(perfil));
        service =
                new PerfilService(
                        repository,
                        mock(CategoriaService.class),
                        mock(ProgresoMisionMapper.class),
                        mock(PerfilMapper.class),
                        new DonacionMapper(new BienMapper()),
                        mock(NotificacionesPort.class),
                        mock(DifusorDeHitosService.class));
    }

    @Test
    void registrarDosVecesLaMismaDonacionSoloSumaUnaVez() {
        service.registrar(1L, registro(10L, 3));
        service.registrar(1L, registro(10L, 3));

        assertEquals(1, perfil.getTotalDonaciones());
        assertEquals(3, perfil.getTotalBienesDonados());
        assertTrue(service.tieneDonacionRegistrada(1L, 10L));
    }

    @Test
    void registrarDonacionesDistintasSumaAmbas() {
        service.registrar(1L, registro(10L, 3));
        service.registrar(1L, registro(11L, 2));

        assertEquals(2, perfil.getTotalDonaciones());
        assertEquals(5, perfil.getTotalBienesDonados());
        assertFalse(service.tieneDonacionRegistrada(1L, 12L));
    }

    private RegistrarDonacionRequestDTO registro(Long donacionId, double cantidad) {
        return new RegistrarDonacionRequestDTO(
                donacionId,
                fecha,
                List.of(new BienDTO("Arroz", cantidad, "Alimentos", "Arroz")),
                1L);
    }
}
