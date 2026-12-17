package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada;

import java.time.LocalDate;
import java.util.List;

public record ActualizarDescripcionDonacionReponseDTO(
        Long id, String descripcion, LocalDate fecha, List<BienResponseDTO> bienes) {}
