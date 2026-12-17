package ar.edu.utn.frba.ddsi.donaciones.models.entities.enums;

public enum TipoTransicionDonacion {
    ASIGNAR, // Deposito --> Asignada
    PLANIFICAR_ENTREGA, // Asignada --> ListaParaEntregar
    INICIAR_TRASLADO, // ListaParaEntregar -->  EnTraslado
    ENTREGAR, // EnTraslado --> Entregada
    FALLAR_ENTREGA, // EnTraslado --> EntregaFallida
    VOLVER_A_DEPOSITO, // EntregaFallida --> Deposito
    VENCER, // Deposito --> Vencida o Asingada --> Vencida
    REASIGNAR_POR_FALLO, // NUEVA: EntregaFallida --> Asignada
    RESTAURAR // Vencida --> estado anterior (Deposito o Asignada)
}
