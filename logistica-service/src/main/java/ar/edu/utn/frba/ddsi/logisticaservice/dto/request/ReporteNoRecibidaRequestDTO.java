package ar.edu.utn.frba.ddsi.logisticaservice.dto.request;

import jakarta.validation.constraints.Size;

public record ReporteNoRecibidaRequestDTO(@Size(max = 255) String motivo) {}
