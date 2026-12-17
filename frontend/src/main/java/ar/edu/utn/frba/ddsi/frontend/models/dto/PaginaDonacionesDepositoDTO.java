package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.util.List;

public record PaginaDonacionesDepositoDTO(
        List<DonacionDepositoDTO> items, boolean haySiguiente, String siguienteCursor) {}
