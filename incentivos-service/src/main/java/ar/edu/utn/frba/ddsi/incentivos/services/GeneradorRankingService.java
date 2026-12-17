package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.dto.UsuarioRankingDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MisionesCompletadasRankingResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.PosicionRanking;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.RankingMensual;
import ar.edu.utn.frba.ddsi.incentivos.repositories.HistorialRankingRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.PerfilRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GeneradorRankingService {

    private final PerfilRepository perfilRepository;
    private final HistorialRankingRepository historialRankingRepository;
    private final PerfilService perfilService;

    private static final int TAMANIO_TOP = 10;

    @Transactional(readOnly = true)
    public List<MisionesCompletadasRankingResponseDTO> ejecutarCierreDelMes() {

        List<MisionesCompletadasRankingResponseDTO> metricasDelPeriodoDelCierre =
                perfilService.obtenerCantidadMisionesCompletadasDelPeriodoDeCadaPerfil();

        return metricasDelPeriodoDelCierre;
    }

    @Transactional(readOnly = true)
    public List<UsuarioRankingDTO> obtenerRankingActual() {
        List<MisionesCompletadasRankingResponseDTO> ordenados =
                ejecutarCierreDelMes().stream()
                        .sorted(
                                Comparator.comparingInt(
                                                MisionesCompletadasRankingResponseDTO
                                                        ::cantidadMisionesCompletadas)
                                        .reversed())
                        .toList();

        return IntStream.range(0, ordenados.size())
                .mapToObj(
                        i ->
                                new UsuarioRankingDTO(
                                        i + 1,
                                        ordenados.get(i).perfilId(),
                                        ordenados.get(i).nombre(),
                                        ordenados.get(i).cantidadMisionesCompletadas()))
                .toList();
    }

    // Para la pantalla de admin
    @Transactional(readOnly = true)
    public List<UsuarioRankingDTO> obtenerTopRankingActual() {
        List<MisionesCompletadasRankingResponseDTO> top =
                perfilRepository.topPorMisionesCompletadas(
                        YearMonth.now(), PageRequest.of(0, TAMANIO_TOP));

        return IntStream.range(0, top.size())
                .mapToObj(
                        i ->
                                new UsuarioRankingDTO(
                                        i + 1,
                                        top.get(i).perfilId(),
                                        top.get(i).nombre(),
                                        top.get(i).cantidadMisionesCompletadas()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<YearMonth> obtenerPeriodosRegistrados() {
        return historialRankingRepository.findAll().stream()
                .map(RankingMensual::getPeriodo)
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioRankingDTO> obtenerRankingDelPeriodo(YearMonth periodo) {
        return historialRankingRepository.findByPeriodo(periodo).stream()
                .flatMap(r -> r.getPosicionesDelRanking().stream())
                .sorted(Comparator.comparingInt(PosicionRanking::getPuesto))
                .map(
                        p ->
                                new UsuarioRankingDTO(
                                        p.getPuesto(),
                                        p.getPerfil().getId(),
                                        p.getNombre(),
                                        p.getMisionesCompletadas()))
                .toList();
    }

    @Scheduled(cron = "0 59 23 L * *", zone = "America/Argentina/Buenos_Aires")
    @Transactional
    public void cerrarMes() {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));
        YearMonth periodo = YearMonth.from(hoy);

        if (historialRankingRepository.findByPeriodo(periodo).isEmpty()) {
            persistirRankingMensual(obtenerRankingActual(), hoy, periodo);
        }
    }

    @Transactional
    public void persistirRankingMensual(
            List<UsuarioRankingDTO> rankingProcesado, LocalDate fechaHoy, YearMonth periodo) {

        List<PosicionRanking> posicionesRanking = new ArrayList<>();

        for (UsuarioRankingDTO usuarioRankingDTO : rankingProcesado) {

            Perfil perfil =
                    perfilRepository
                            .findById(usuarioRankingDTO.perfilId())
                            .orElseThrow(
                                    () ->
                                            new RuntimeException(
                                                    "Perfil no encontrado para perfilId: "
                                                            + usuarioRankingDTO.perfilId()));

            PosicionRanking posicion =
                    new PosicionRanking(
                            usuarioRankingDTO.posicion(),
                            perfil,
                            usuarioRankingDTO.nombre(),
                            usuarioRankingDTO.cantidadMisionesCompletadas());

            posicionesRanking.add(posicion);
        }

        RankingMensual rankingObj = new RankingMensual(periodo, fechaHoy, posicionesRanking);

        historialRankingRepository.save(rankingObj);
    }
}
