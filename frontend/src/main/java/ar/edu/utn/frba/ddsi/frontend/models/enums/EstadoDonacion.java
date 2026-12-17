package ar.edu.utn.frba.ddsi.frontend.models.enums;

import ar.edu.utn.frba.ddsi.frontend.models.presentation.CatalogoEstados;

public enum EstadoDonacion {
    PENDIENTE,
    EN_CAMINO,
    ENTREGADA,
    CANCELADA,
    DEPOSITO,
    LISTA_PARA_ENTREGAR,
    ASIGNADA,
    ENTREGA_FALLIDA,
    VENCIDA;

    public String getEtiqueta() {
        return CatalogoEstados.resolver(CatalogoEstados.Entidad.DONACION, this).etiqueta();
    }

    public static EstadoDonacion desdeBackend(String estado) {
        return switch (estado) {
            case "Deposito" -> DEPOSITO;
            case "ListaParaEntregar" -> LISTA_PARA_ENTREGAR;
            case "Asignada" -> ASIGNADA;
            case "EnTraslado" -> EN_CAMINO;
            case "Entregada" -> ENTREGADA;
            case "EntregaFallida" -> ENTREGA_FALLIDA;
            case "Vencida" -> VENCIDA;
            default ->
                    throw new IllegalArgumentException("Estado de donación desconocido: " + estado);
        };
    }
}
