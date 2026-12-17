package ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.request.*;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Camion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Donacion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Entrega;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

public final class RoutingMapper {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private RoutingMapper() {}

    public static PlanRouteRequestDTO toDto(List<Camion> camiones, List<Entrega> entregas) {

        return new PlanRouteRequestDTO(
                UUID.randomUUID().toString(),
                buildTimeWindow(),
                buildWarehouse(),
                entregas.stream().map(RoutingMapper::toDeliveryDTO).toList(),
                camiones.stream().map(RoutingMapper::toTruckDTO).toList());
    }

    // TRUCK

    private static TruckDTO toTruckDTO(Camion c) {

        return new TruckDTO(c.getId(), c.getCapacidadCarga(), c.getVolumen());
    }

    // DELIVERY

    private static DeliveryDTO toDeliveryDTO(Entrega e) {

        return new DeliveryDTO(
                String.valueOf(e.getId()),
                getLat(e),
                getLng(e),
                getAddress(e),
                calculateWeight(e),
                calculateVolume(e));
    }

    // TIME WINDOW

    private static TimeWindowDTO buildTimeWindow() {

        OffsetDateTime now = OffsetDateTime.now();

        OffsetDateTime start = now.withHour(9).withMinute(0).withSecond(0);
        OffsetDateTime end = now.withHour(18).withMinute(0).withSecond(0);

        return new TimeWindowDTO(start.format(FORMATTER), end.format(FORMATTER));
    }

    // WAREHOUSE

    public static WareHouseDTO buildWarehouse() {

        return new WareHouseDTO(-34.3556, -58.42015, "Av. Corrientes 1234, CABA");
    }

    // HELPERS DELIVERY

    private static Double calculateWeight(Entrega e) {

        return e.getDonaciones().stream().mapToDouble(Donacion::getPesoKg).sum();
    }

    private static Double calculateVolume(Entrega e) {

        return e.getDonaciones().stream().mapToDouble(Donacion::getVolumenM3).sum();
    }

    private static Double getLat(Entrega e) {

        return e.getEntidad().getDireccion().latitud();
    }

    private static Double getLng(Entrega e) {

        return e.getEntidad().getDireccion().longitud();
    }

    private static String getAddress(Entrega e) {

        return e.getEntidad().getDireccion().direccionTexto();
    }
}
