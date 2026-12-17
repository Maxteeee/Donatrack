package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import java.time.LocalDate;

public record SegmentacionKey(
        SubCategoria subCategoria, LocalDate fechaVencimiento, Boolean usado) {}
