package ar.edu.utn.frba.ddsi.donaciones.dto.Client;

import java.time.LocalDate;

public record ConfirmarDonacionDTO(Long donacionId, LocalDate fecha, Long entidadId) {}
