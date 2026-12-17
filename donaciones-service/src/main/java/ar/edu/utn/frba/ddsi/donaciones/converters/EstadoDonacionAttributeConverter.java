package ar.edu.utn.frba.ddsi.donaciones.converters;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Asignada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Deposito;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EnTraslado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EntregaFallida;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Entregada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.ListaParaEntregar;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Vencida;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class EstadoDonacionAttributeConverter
        implements AttributeConverter<EstadoDonacion, String> {
    @Override
    public String convertToDatabaseColumn(EstadoDonacion estadoDonacion) {
        if (estadoDonacion == null) {
            return null;
        }

        String estado = "";

        if (estadoDonacion instanceof Asignada) {
            estado = "ASIGNADA";
        }
        if (estadoDonacion instanceof Deposito) {
            estado = "DEPOSITO";
        }
        if (estadoDonacion instanceof EnTraslado) {
            estado = "EN_TRASLADO";
        }
        if (estadoDonacion instanceof Entregada) {
            estado = "ENTREGADA";
        }
        if (estadoDonacion instanceof EntregaFallida) {
            estado = "ENTREGA_FALLIDA";
        }
        if (estadoDonacion instanceof ListaParaEntregar) {
            estado = "LISTA_PARA_ENTREGAR";
        }
        if (estadoDonacion instanceof Vencida) {
            estado = "VENCIDA";
        }
        return estado;
    }

    @Override
    public EstadoDonacion convertToEntityAttribute(String s) {
        if (s == null) {
            return null;
        }

        return switch (s) {
            case "ASIGNADA" -> new Asignada();
            case "DEPOSITO" -> new Deposito();
            case "EN_TRASLADO" -> new EnTraslado();
            case "ENTREGADA" -> new Entregada();
            case "ENTREGA_FALLIDA" -> new EntregaFallida();
            case "LISTA_PARA_ENTREGAR" -> new ListaParaEntregar();
            case "VENCIDA" -> new Vencida();
            default -> null;
        };
    }
}
