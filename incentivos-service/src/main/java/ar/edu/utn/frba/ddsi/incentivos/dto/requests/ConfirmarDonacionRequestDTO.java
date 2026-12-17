package ar.edu.utn.frba.ddsi.incentivos.dto.requests;

import java.time.LocalDate;

public record ConfirmarDonacionRequestDTO(Long donacionId, LocalDate fecha, Long entidadId) {}
