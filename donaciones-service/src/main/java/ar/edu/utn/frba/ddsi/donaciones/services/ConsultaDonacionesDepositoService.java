package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.converters.EstadoDonacionAttributeConverter;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Asignada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Deposito;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EnTraslado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EntregaFallida;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Entregada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.ListaParaEntregar;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Vencida;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository.FilaGestion;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultaDonacionesDepositoService {
    private static final int LIMITE_MAXIMO = 50;
    private static final EstadoDonacionAttributeConverter CONVERTIDOR_ESTADO =
            new EstadoDonacionAttributeConverter();
    private static final List<byte[]> CODIGOS_ESTADO =
            List.<EstadoDonacion>of(
                            new Deposito(),
                            new Asignada(),
                            new ListaParaEntregar(),
                            new EnTraslado(),
                            new Entregada(),
                            new EntregaFallida(),
                            new Vencida())
                    .stream()
                    .map(ConsultaDonacionesDepositoService::codigoBinario)
                    .toList();

    private final DonacionSegmentadaRepository repositorio;

    public ConsultaDonacionesDepositoService(DonacionSegmentadaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Transactional(readOnly = true)
    public Pagina consultar(Filtro filtro, int limite, Long despuesDe) {
        if (limite < 1 || limite > LIMITE_MAXIMO) {
            throw new IllegalArgumentException("El límite debe estar entre 1 y " + LIMITE_MAXIMO);
        }
        if (despuesDe != null && despuesDe <= 0) {
            throw new IllegalArgumentException("El cursor debe ser un ID positivo");
        }

        Filtro efectivo = filtro == null ? new Filtro(null, null, null, null, null) : filtro;
        if (efectivo.entidadAsignadaId() != null && efectivo.entidadAsignadaId() <= 0) {
            throw new IllegalArgumentException("La entidad asignada debe ser un ID positivo");
        }
        if (efectivo.registradaDesde() != null
                && efectivo.registradaHasta() != null
                && efectivo.registradaDesde().isAfter(efectivo.registradaHasta())) {
            throw new IllegalArgumentException(
                    "registradaDesde no puede ser posterior a registradaHasta");
        }
        List<byte[]> codigos =
                efectivo.estado() == null
                        ? CODIGOS_ESTADO
                        : List.of(codigoBinario(efectivo.estado()));
        List<FilaGestion> filas =
                repositorio.buscarPaginaParaGestion(
                        despuesDe == null ? 0L : despuesDe,
                        codigos,
                        efectivo.entidadAsignadaId(),
                        efectivo.registradaDesde(),
                        efectivo.registradaHasta(),
                        efectivo.fechaVencimiento(),
                        PageRequest.of(0, limite + 1));
        boolean haySiguiente = filas.size() > limite;
        List<Donacion> items =
                filas.subList(0, Math.min(limite, filas.size())).stream()
                        .map(ConsultaDonacionesDepositoService::toDonacion)
                        .toList();
        Long siguienteCursor = haySiguiente ? items.getLast().id() : null;
        return new Pagina(items, haySiguiente, siguienteCursor);
    }

    @Transactional(readOnly = true)
    public Map<Long, DatosBienesGestion> consultarDatosBienes(Collection<Long> ids) {
        var resultados = new LinkedHashMap<Long, DatosBienesGestion>();
        var unicos = new LinkedHashSet<>(ids);
        unicos.forEach(id -> resultados.put(id, new DatosBienesGestion(null, null)));
        if (!unicos.isEmpty()) {
            for (var fila : repositorio.resumirBienesParaGestion(unicos)) {
                Double cantidad = fila.getTotal();
                if (fila.getBienes() == 0
                        || !fila.getBienes().equals(fila.getCantidades())
                        || cantidad == null
                        || !Double.isFinite(cantidad)) {
                    cantidad = null;
                }
                resultados.put(
                        fila.getId(), new DatosBienesGestion(cantidad, fila.getFechaVencimiento()));
            }
        }
        return resultados;
    }

    @Transactional(readOnly = true)
    public Map<Long, String> consultarNombresDonantes(Collection<Long> ids) {
        var resultados = new LinkedHashMap<Long, String>();
        var unicos = new LinkedHashSet<>(ids);
        unicos.forEach(id -> resultados.put(id, null));
        if (!unicos.isEmpty()) {
            for (var segmento : repositorio.buscarConDonanteParaGestionPorIds(unicos)) {
                resultados.put(segmento.getId(), segmento.getDonante().nombre());
            }
        }
        return resultados;
    }

    public record DatosBienesGestion(Double cantidad, LocalDate fechaVencimiento) {}

    private static byte[] codigoBinario(EstadoDonacion estado) {
        String codigo = CONVERTIDOR_ESTADO.convertToDatabaseColumn(estado);
        if (codigo.isEmpty()) {
            throw new IllegalArgumentException("Estado de donación desconocido");
        }
        return codigo.getBytes(StandardCharsets.US_ASCII);
    }

    private static Donacion toDonacion(FilaGestion fila) {
        EntidadAsignada entidad =
                fila.getEntidadId() == null
                        ? null
                        : new EntidadAsignada(fila.getEntidadId(), fila.getEntidadRazonSocial());
        return new Donacion(
                fila.getId(),
                CONVERTIDOR_ESTADO.convertToDatabaseColumn(fila.getEstadoActual()),
                fila.getFechaRegistro(),
                fila.getDestacada(),
                fila.getArticulo(),
                fila.getUnidadMedida(),
                entidad);
    }

    public record Filtro(
            EstadoDonacion estado,
            Long entidadAsignadaId,
            LocalDate registradaDesde,
            LocalDate registradaHasta,
            LocalDate fechaVencimiento) {}

    public record Pagina(List<Donacion> items, boolean haySiguiente, Long siguienteCursor) {}

    public record Donacion(
            Long id,
            String estado,
            LocalDate fechaRegistro,
            boolean destacada,
            String articulo,
            UnidadMedida unidadMedida,
            EntidadAsignada entidadAsignada) {}

    public record EntidadAsignada(Long id, String razonSocial) {}
}
