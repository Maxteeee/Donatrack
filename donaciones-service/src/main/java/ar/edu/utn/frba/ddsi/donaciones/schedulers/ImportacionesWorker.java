package ar.edu.utn.frba.ddsi.donaciones.schedulers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.ImportacionResumen;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.LectorCSV;
import ar.edu.utn.frba.ddsi.donaciones.repositories.*;
import ar.edu.utn.frba.ddsi.donaciones.services.ImportacionLoteProcesador;
import ar.edu.utn.frba.ddsi.donaciones.services.ImportacionPersistencia;
import jakarta.annotation.PreDestroy;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Un coordinador prepara los lotes; un pool acotado realiza las llamadas HTTP. Una sola instancia.
 */
@Component
@Slf4j
public class ImportacionesWorker {
    private final ImportacionRepository importaciones;
    private final ImportacionFilaRepository filas;
    private final ImportacionPersistencia persistencia;
    private final ImportacionLoteProcesador procesador;
    private final LectorCSV lector;
    private final int cantidadWorkers;
    private final ExecutorService executor;
    private final Semaphore cupos;
    private final Set<LoteId> reservas = ConcurrentHashMap.newKeySet();

    private record LoteId(UUID importacionId, long lote) {}

    private UUID archivoActual;
    private long checkpoint;
    private LectorCSV.Cursor cursor;
    private int proximaPosicion;
    private boolean apagando;

    @Autowired
    public ImportacionesWorker(
            ImportacionRepository importaciones,
            ImportacionFilaRepository filas,
            ImportacionPersistencia persistencia,
            ImportacionLoteProcesador procesador,
            LectorCSV lector,
            @Value("${app.importaciones.workers:2}") int cantidadWorkers) {
        this(
                importaciones,
                filas,
                persistencia,
                procesador,
                lector,
                cantidadWorkers,
                crearExecutor(cantidadWorkers));
    }

    public ImportacionesWorker(
            ImportacionRepository importaciones,
            ImportacionFilaRepository filas,
            ImportacionPersistencia persistencia,
            ImportacionLoteProcesador procesador,
            LectorCSV lector,
            int cantidadWorkers,
            ExecutorService executor) {
        if (cantidadWorkers <= 0)
            throw new IllegalArgumentException("La cantidad de workers debe ser positiva");
        this.importaciones = importaciones;
        this.filas = filas;
        this.persistencia = persistencia;
        this.procesador = procesador;
        this.lector = lector;
        this.cantidadWorkers = cantidadWorkers;
        this.executor = executor;
        this.cupos = new Semaphore(cantidadWorkers);
    }

    private static ExecutorService crearExecutor(int cantidad) {
        if (cantidad <= 0)
            throw new IllegalArgumentException("La cantidad de workers debe ser positiva");
        return Executors.newFixedThreadPool(
                cantidad, Thread.ofPlatform().name("importaciones-worker-", 0).factory());
    }

    @Scheduled(fixedDelayString = "${app.importaciones.intervalo-ms:2000}")
    public synchronized void ejecutar() {
        if (apagando || cupos.availablePermits() == 0) return;
        List<UUID> activas = new ArrayList<>(importaciones.buscarActivas());
        if (activas.isEmpty()) {
            cerrarCursor();
            return;
        }
        int inicio = Math.floorMod(proximaPosicion, activas.size());
        Collections.rotate(activas, -inicio);
        proximaPosicion = (inicio + 1) % activas.size();
        int preparados = 0;
        int asignados = 0;
        boolean progreso = true;
        while (progreso && cupos.availablePermits() > 0 && asignados < cantidadWorkers) {
            progreso = false;
            for (UUID id : activas) {
                if (asignados >= cantidadWorkers || !cupos.tryAcquire()) return;
                boolean entregado = false;
                try {
                    ImportacionResumen i = importaciones.findResumenById(id).orElseThrow();
                    if (!Set.of("PENDIENTE", "EN_PROCESO").contains(i.getEstado())) continue;
                    Long lote = buscarLote(id);
                    if (lote == null && !i.isLecturaTerminada() && preparados < cantidadWorkers) {
                        preparados++;
                        progreso = true;
                        if (!prepararLote(i)) continue;
                        lote = buscarLote(id);
                    }
                    if (lote != null) {
                        entregado = asignar(id, lote);
                        if (entregado) asignados++;
                        progreso |= entregado;
                    }
                } catch (RuntimeException e) {
                    cerrarCursor();
                    log.error("No se pudo continuar la importación {}", id, e);
                    if (e instanceof RejectedExecutionException) return;
                } finally {
                    if (!entregado) cupos.release();
                }
            }
        }
    }

    private Long buscarLote(UUID id) {
        List<Long> ocupados =
                reservas.stream()
                        .filter(r -> r.importacionId().equals(id))
                        .map(LoteId::lote)
                        .toList();
        // Los lotes comienzan en 1; el centinela evita un NOT IN vacío.
        if (ocupados.isEmpty()) ocupados = List.of(0L);
        return filas
                .buscarLotesDisponibles(id, Instant.now(), ocupados, PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .orElse(null);
    }

    private boolean asignar(UUID id, long lote) {
        LoteId clave = new LoteId(id, lote);
        if (!reservas.add(clave)) return false;
        try {
            executor.execute(
                    () -> {
                        try {
                            procesador.procesar(id, lote);
                        } catch (RuntimeException e) {
                            log.error(
                                    "No se pudo procesar el lote {} de la importación {}",
                                    lote,
                                    id,
                                    e);
                        } finally {
                            reservas.remove(clave);
                            cupos.release();
                        }
                    });
            return true;
        } catch (RuntimeException e) {
            reservas.remove(clave);
            throw e;
        }
    }

    private boolean prepararLote(ImportacionResumen i) {
        UUID id = i.getId();
        LectorCSV.Lote lote;
        boolean reabrir =
                cursor == null || !id.equals(archivoActual) || checkpoint != i.getUltimoRegistro();
        byte[] contenido = reabrir ? importaciones.contenido(id) : null;
        try {
            if (reabrir) {
                cerrarCursor();
                cursor = lector.abrir(new ByteArrayInputStream(contenido), i.getUltimoRegistro());
                archivoActual = id;
                checkpoint = i.getUltimoRegistro();
            }
            lote = cursor.siguiente(250);
        } catch (RuntimeException e) {
            cerrarCursor();
            persistencia.fallar(id);
            log.warn("CSV ilegible en importación {}", id);
            return false;
        }
        persistencia.guardarLote(id, i.getUltimoRegistro(), lote);
        if (!lote.filas().isEmpty()) checkpoint = lote.filas().getLast().numero();
        if (lote.fin()) cerrarCursor();
        return true;
    }

    private void cerrarCursor() {
        if (cursor != null) {
            try {
                cursor.close();
            } catch (RuntimeException e) {
                log.debug("No se pudo cerrar el CSV", e);
            }
        }
        cursor = null;
        archivoActual = null;
    }

    @PreDestroy
    public void cerrar() {
        synchronized (this) {
            if (apagando) return;
            apagando = true;
            cerrarCursor();
            executor.shutdown();
        }
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) executor.shutdownNow();
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
