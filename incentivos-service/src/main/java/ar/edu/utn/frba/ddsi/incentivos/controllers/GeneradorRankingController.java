package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.incentivos.dto.UsuarioRankingDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MisionesCompletadasRankingResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.services.GeneradorRankingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Ranking Mensual", description = "Endpoints para generar el ranking y persistirlo")
@RequestMapping("/api/ranking")
public class GeneradorRankingController {

    private final GeneradorRankingService generadorRankingService;

    @GetMapping("/cierre-mensual")
    public ResponseEntity<List<MisionesCompletadasRankingResponseDTO>> obtenerRankingMensual() {

        List<MisionesCompletadasRankingResponseDTO> historialMensual =
                generadorRankingService.ejecutarCierreDelMes();

        return ResponseEntity.ok(historialMensual);
    }

    @GetMapping("/actual")
    public ResponseEntity<List<UsuarioRankingDTO>> obtenerRankingActual() {
        return ResponseEntity.ok(generadorRankingService.obtenerTopRankingActual());
    }

    @GetMapping("/periodos")
    public ResponseEntity<List<YearMonth>> obtenerPeriodos() {
        return ResponseEntity.ok(generadorRankingService.obtenerPeriodosRegistrados());
    }

    @GetMapping("/periodos/{periodo}")
    public ResponseEntity<List<UsuarioRankingDTO>> obtenerRankingDelPeriodo(
            @PathVariable YearMonth periodo) {
        return ResponseEntity.ok(generadorRankingService.obtenerRankingDelPeriodo(periodo));
    }

    @PostMapping("/persistir")
    public ResponseEntity<String> guardarRankingProcesado(
            @RequestBody @Valid List<UsuarioRankingDTO> rankingInput) {

        LocalDate fechaHoy = LocalDate.now();
        YearMonth periodo = YearMonth.now().minusMonths(1);

        generadorRankingService.persistirRankingMensual(rankingInput, fechaHoy, periodo);

        return ResponseEntity.ok("Ranking mensual guardado con exito en la API de persistencia.");
    }
}
