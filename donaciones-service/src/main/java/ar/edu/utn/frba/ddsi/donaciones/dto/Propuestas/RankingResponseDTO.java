package ar.edu.utn.frba.ddsi.donaciones.dto.Propuestas;

import java.util.List;

public record RankingResponseDTO(String algoritmo, List<ElementoRankingResponseDTO> entradas) {}
