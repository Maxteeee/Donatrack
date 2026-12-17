package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import ar.edu.utn.frba.ddsi.donaciones.clients.ImportacionesLoteClient;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importaciones.ImportacionFila;
import ar.edu.utn.frba.ddsi.donaciones.repositories.ImportacionFilaRepository;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;

/** Procesa un lote reservado; sus entidades y sus transacciones pertenecen a esta tarea. */
@Slf4j
@Service
public class ImportacionLoteProcesador {
    private final ImportacionFilaRepository filas;
    private final ImportacionPersistencia persistencia;
    private final ImportacionesLoteClient client;
    private final long[] demoras;

    public ImportacionLoteProcesador(
            ImportacionFilaRepository filas,
            ImportacionPersistencia persistencia,
            ImportacionesLoteClient client,
            @Value("${app.importaciones.reintentos-segundos:30,120,600}") String demoras) {
        this.filas = filas;
        this.persistencia = persistencia;
        this.client = client;
        this.demoras =
                Arrays.stream(demoras.split(","))
                        .map(String::trim)
                        .mapToLong(Long::parseLong)
                        .toArray();
        if (this.demoras.length != 3 || Arrays.stream(this.demoras).anyMatch(n -> n <= 0))
            throw new IllegalArgumentException("Se requieren tres demoras positivas");
    }

    public void procesar(UUID id, long lote) {
        if (Thread.currentThread().isInterrupted()) return;
        List<ImportacionFila> registros =
                filas.buscarDisponiblesDelLote(id, lote, Instant.now(), PageRequest.of(0, 250));
        for (String etapa :
                List.of("CREAR_CUENTA", "SINCRONIZAR_CONTACTO", "CREAR_PERFIL", "ACTIVAR_CUENTA")) {
            if (Thread.currentThread().isInterrupted()) return;
            List<ImportacionFila> grupo =
                    registros.stream()
                            .filter(
                                    f ->
                                            "PENDIENTE".equals(f.getEstado())
                                                    && etapa.equals(f.getEtapa())
                                                    && !f.getProximoIntento()
                                                            .isAfter(Instant.now()))
                            .toList();
            if (grupo.isEmpty()) continue;
            long inicio = System.nanoTime();
            Map<String, Lotes.Resultado> resultados = new HashMap<>();
            String error = null;
            boolean transitorio = true;
            try {
                Set<String> repetidas = new HashSet<>();
                for (Lotes.Resultado r : client.ejecutar(etapa, grupo)) {
                    if (r != null
                            && r.clave() != null
                            && resultados.putIfAbsent(r.clave(), r) != null)
                        repetidas.add(r.clave());
                }
                repetidas.forEach(resultados::remove);
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                error = "HTTP_" + status;
                transitorio = status == 408 || status == 429 || status >= 500;
            } catch (RuntimeException e) {
                error = "ERROR_TEMPORAL";
            }
            long finHttp = System.nanoTime();
            if (Thread.currentThread().isInterrupted()) {
                log.debug(
                        "Importación {} lote {} etapa {}: registros={}, httpMs={}, estado=INTERRUMPIDA",
                        id,
                        lote,
                        etapa,
                        grupo.size(),
                        TimeUnit.NANOSECONDS.toMillis(finHttp - inicio));
                return;
            }
            boolean guardado = false;
            try {
                persistencia.guardarResultados(
                        id, grupo, resultados, error, transitorio, demoras, Instant.now());
                guardado = true;
            } finally {
                long fin = System.nanoTime();
                long exitosos =
                        guardado
                                ? grupo.stream().filter(f -> !etapa.equals(f.getEtapa())).count()
                                : 0;
                if (guardado) {
                    long reintentos =
                            grupo.stream()
                                    .filter(
                                            f ->
                                                    "PENDIENTE".equals(f.getEstado())
                                                            && etapa.equals(f.getEtapa()))
                                    .count();
                    if (reintentos > 0)
                        log.warn(
                                "Importación con reintentos pendientes: importacionId={}, lote={}, etapa={}, cantidad={}",
                                id,
                                lote,
                                etapa,
                                reintentos);
                }
                log.debug(
                        "Importación {} lote {} etapa {}: primeraClave={}, registros={}, exitosos={}, httpMs={}, bdMs={}, totalMs={}, guardado={}",
                        id,
                        lote,
                        etapa,
                        grupo.getFirst().clave(),
                        grupo.size(),
                        exitosos,
                        TimeUnit.NANOSECONDS.toMillis(finHttp - inicio),
                        TimeUnit.NANOSECONDS.toMillis(fin - finHttp),
                        TimeUnit.NANOSECONDS.toMillis(fin - inicio),
                        guardado);
            }
        }
    }
}
