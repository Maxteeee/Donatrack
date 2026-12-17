package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.converters.EstadoDonacionAttributeConverter;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService.DatosBienesGestion;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService.Filtro;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService.Pagina;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Controller;

@Controller
public class DonacionesGraphQlController {
    private static final Pattern ID_DECIMAL = Pattern.compile("[0-9]+");
    private static final Pattern FECHA_ISO = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");
    private static final EstadoDonacionAttributeConverter CONVERTIDOR =
            new EstadoDonacionAttributeConverter();

    private final ConsultaDonacionesDepositoService consulta;

    public DonacionesGraphQlController(ConsultaDonacionesDepositoService consulta) {
        this.consulta = consulta;
    }

    @QueryMapping
    public Pagina donacionesParaGestion(
            @Argument FiltroDonacionesGestion filtro,
            @Argument int limite,
            @Argument String despuesDe) {
        if (limite < 1 || limite > 50) {
            throw new ArgumentoDepositoInvalido("El límite debe estar entre 1 y 50");
        }
        Filtro validado = validar(filtro);
        Long cursor = idPositivo(despuesDe, "El cursor");
        return consulta.consultar(validado, limite, cursor);
    }

    @BatchMapping(typeName = "DonacionGestion", field = "datosBienes")
    public Map<Donacion, DatosBienesGestion> datosBienes(List<Donacion> origenes) {
        var datos =
                consulta.consultarDatosBienes(
                        origenes.stream().map(Donacion::id).distinct().toList());
        var resultados = new LinkedHashMap<Donacion, DatosBienesGestion>();
        origenes.forEach(
                origen ->
                        resultados.put(
                                origen,
                                datos.getOrDefault(
                                        origen.id(), new DatosBienesGestion(null, null))));
        return resultados;
    }

    @BatchMapping(typeName = "DonacionGestion", field = "nombreDonante")
    public Map<Donacion, String> nombreDonante(List<Donacion> origenes) {
        var nombres =
                consulta.consultarNombresDonantes(
                        origenes.stream().map(Donacion::id).distinct().toList());
        var resultados = new LinkedHashMap<Donacion, String>();
        origenes.forEach(origen -> resultados.put(origen, nombres.get(origen.id())));
        return resultados;
    }

    private static Long idPositivo(String valor, String campo) {
        String mensaje = campo + " debe ser un ID decimal positivo";
        if (valor == null) {
            return null;
        }
        if (!ID_DECIMAL.matcher(valor).matches()) {
            throw new ArgumentoDepositoInvalido(mensaje);
        }
        try {
            long id = Long.parseLong(valor);
            if (id == 0) {
                throw new ArgumentoDepositoInvalido(mensaje);
            }
            return id;
        } catch (NumberFormatException ex) {
            throw new ArgumentoDepositoInvalido(mensaje);
        }
    }

    private static Filtro validar(FiltroDonacionesGestion entrada) {
        if (entrada == null) {
            return null;
        }
        var estado = CONVERTIDOR.convertToEntityAttribute(entrada.estado());
        if (entrada.estado() != null && estado == null) {
            throw new ArgumentoDepositoInvalido("Estado de donación desconocido");
        }
        Long entidad = idPositivo(entrada.entidadAsignadaId(), "La entidad asignada");
        LocalDate desde = fecha(entrada.registradaDesde(), "registradaDesde");
        LocalDate hasta = fecha(entrada.registradaHasta(), "registradaHasta");
        LocalDate vencimiento = fecha(entrada.fechaVencimiento(), "fechaVencimiento");
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new ArgumentoDepositoInvalido(
                    "registradaDesde no puede ser posterior a registradaHasta");
        }
        return estado == null
                        && entidad == null
                        && desde == null
                        && hasta == null
                        && vencimiento == null
                ? null
                : new Filtro(estado, entidad, desde, hasta, vencimiento);
    }

    private static LocalDate fecha(String valor, String campo) {
        if (valor == null) {
            return null;
        }
        String mensaje = campo + " debe ser una fecha real con formato YYYY-MM-DD";
        if (!FECHA_ISO.matcher(valor).matches()) {
            throw new ArgumentoDepositoInvalido(mensaje);
        }
        try {
            return LocalDate.parse(valor);
        } catch (DateTimeParseException ex) {
            throw new ArgumentoDepositoInvalido(mensaje);
        }
    }

    public record FiltroDonacionesGestion(
            String estado,
            String entidadAsignadaId,
            String registradaDesde,
            String registradaHasta,
            String fechaVencimiento) {}

    @GraphQlExceptionHandler
    public GraphQLError argumentoInvalido(
            ArgumentoDepositoInvalido error, GraphqlErrorBuilder<?> builder) {
        return builder.errorType(ErrorType.BAD_REQUEST).message(error.getMessage()).build();
    }

    private static final class ArgumentoDepositoInvalido extends RuntimeException {
        private ArgumentoDepositoInvalido(String mensaje) {
            super(mensaje);
        }
    }
}
