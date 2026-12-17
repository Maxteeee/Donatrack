package ar.edu.utn.frba.ddsi.donaciones.dto.Client;

import java.time.LocalDate;
import java.util.List;

public record DatosDonacionDTO(
        Long donacionId, LocalDate fecha, List<BienDTO> bienes, Long donanteId) {}
