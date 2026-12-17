package ar.edu.utn.frba.ddsi.frontend.models.dto;

public record DonanteRankingDTO(
        int posicion, Long donanteId, String nombre, int cantidadMisionesCompletadas) {}
