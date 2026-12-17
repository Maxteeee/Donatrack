package ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response;

// Respuesta inmediata a la request
public record PlanRouteResponseDTO(String requestId, String status) {}

/* Opcional el status usarlo como ENUM

public enum PlanningStatus {
    PENDING,
    PROCESSING,
    COMPLETED,
    FAILED
}

El atributo seria: PlanningStatus status
*/
