package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importaciones.*;
import ar.edu.utn.frba.ddsi.donaciones.repositories.*;
import java.time.Instant;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class ImportacionPersistencia {
    private final ImportacionRepository importaciones;
    private final ImportacionFilaRepository filas;
    private final DonanteRepository donantes;
    private final AvisoBienvenidaImportacion bienvenida;

    public ImportacionPersistencia(
            ImportacionRepository importaciones,
            ImportacionFilaRepository filas,
            DonanteRepository donantes,
            AvisoBienvenidaImportacion bienvenida) {
        this.importaciones = importaciones;
        this.filas = filas;
        this.donantes = donantes;
        this.bienvenida = bienvenida;
    }

    @Transactional
    public void guardarLote(UUID id, long ultimo, LectorCSV.Lote lote) {
        importaciones.bloquear(id);
        if ("FALLIDA".equals(importaciones.findResumenById(id).orElseThrow().getEstado())) return;
        List<String> documentos =
                lote.filas().stream()
                        .filter(f -> f.donante() != null)
                        .map(f -> normalizar(f.donante().getDocumento()))
                        .distinct()
                        .toList();
        Set<String> conocidos = new HashSet<>();
        if (!documentos.isEmpty())
            for (Object[] d : donantes.documentosDelLote(documentos))
                conocidos.add(d[0] + ":" + normalizar((String) d[1]));
        for (LectorCSV.Fila entrada : lote.filas()) {
            ImportacionFila f = new ImportacionFila();
            f.setImportacionId(id);
            f.setNumeroRegistro(entrada.numero());
            f.setLote((entrada.numero() - 1) / 250 + 1);
            Donante d = entrada.donante();
            if (d == null) {
                f.setEstado("ERROR");
                f.setEtapa("VALIDAR_FILA");
                f.setUltimoError(entrada.error());
            } else {
                String documento = normalizar(d.getDocumento());
                f.setDocumento(documento);
                f.setTipoDocumento(d.getTipoDocumento().name());
                if (documento.isBlank() || documento.length() > 255) {
                    f.setEstado("ERROR");
                    f.setEtapa("VALIDAR_FILA");
                    f.setDocumento(null);
                    f.setUltimoError("Documento inválido");
                } else if (!conocidos.add(d.getTipoDocumento() + ":" + documento))
                    f.setEstado("DUPLICADO");
                else {
                    d.setDocumento(documento);
                    f.setDonanteId(donantes.save(d).getId());
                    f.setEmail(d.getMedioDefault().getValor());
                    f.setNombre(d.nombre());
                    f.setRol(
                            d instanceof DonanteJuridico
                                    ? "REPRESENTANTE_DONANTE_JURIDICO"
                                    : "DONANTE_HUMANO");
                }
            }
            filas.save(f);
            ultimo = entrada.numero();
        }
        filas.flush();
        importaciones.avanzar(id, ultimo, lote.fin());
        actualizarResumen(id);
    }

    private String normalizar(String documento) {
        return documento.replaceAll("[^0-9A-Za-z]", "");
    }

    @Transactional
    public void guardarResultados(
            UUID id,
            List<ImportacionFila> registros,
            Map<String, Lotes.Resultado> resultados,
            String errorPeticion,
            boolean transitorio,
            long[] demoras,
            Instant ahora) {
        importaciones.bloquear(id);
        for (ImportacionFila f : registros) {
            Lotes.Resultado r = resultados.get(f.clave());
            boolean exito =
                    r != null
                            && r.exito()
                            && (!f.getEtapa().equals("CREAR_CUENTA")
                                    || (r.usuarioAuthId() != null && r.usuarioAuthId() > 0));
            if (exito) {
                if (f.getEtapa().equals("CREAR_CUENTA")) {
                    f.setUsuarioAuthId(r.usuarioAuthId());
                    Donante d = donantes.findById(f.getDonanteId()).orElseThrow();
                    if (d instanceof DonanteHumano h) h.setUsuarioAuthId(r.usuarioAuthId());
                    else
                        ((DonanteJuridico) d)
                                .getRepresentantes()
                                .getFirst()
                                .setUsuarioAuthId(r.usuarioAuthId());
                    donantes.save(d);
                }
                f.setEtapa(siguiente(f.getEtapa()));
                if (f.getEtapa().equals("COMPLETO")) {
                    f.setEstado("COMPLETO");
                    // La cuenta ya está activa: recién ahora sirve mandarle las credenciales.
                    bienvenida.enviar(f);
                }
                f.setIntentos(0);
                f.setUltimoError(null);
                f.setProximoIntento(Instant.EPOCH);
            } else {
                String codigo =
                        errorPeticion != null
                                ? errorPeticion
                                : r == null || r.exito() ? "RESPUESTA_INCOMPLETA" : r.codigo();
                boolean reintentar =
                        errorPeticion != null
                                ? transitorio
                                : r == null
                                        || r.exito()
                                        || !"VALIDACION_O_CONFLICTO".equals(codigo);
                f.setIntentos(f.getIntentos() + 1);
                f.setUltimoError(codigo);
                if (!reintentar || f.getIntentos() > demoras.length) f.setEstado("ERROR");
                else f.setProximoIntento(ahora.plusSeconds(demoras[f.getIntentos() - 1]));
            }
        }
        filas.saveAll(registros);
        filas.flush();
        actualizarResumen(id);
    }

    private String siguiente(String etapa) {
        return switch (etapa) {
            case "CREAR_CUENTA" -> "SINCRONIZAR_CONTACTO";
            case "SINCRONIZAR_CONTACTO" -> "CREAR_PERFIL";
            case "CREAR_PERFIL" -> "ACTIVAR_CUENTA";
            case "ACTIVAR_CUENTA" -> "COMPLETO";
            default -> throw new IllegalArgumentException("Etapa desconocida");
        };
    }

    private void actualizarResumen(UUID id) {
        Map<String, Long> cantidades = new HashMap<>();
        for (Object[] r : filas.contarEstados(id))
            cantidades.put((String) r[0], ((Number) r[1]).longValue());
        var i = importaciones.findResumenById(id).orElseThrow();
        long pendientes = cantidades.getOrDefault("PENDIENTE", 0L),
                errores = cantidades.getOrDefault("ERROR", 0L);
        boolean fin = i.isLecturaTerminada() && pendientes == 0;
        boolean fallida = "FALLIDA".equals(i.getEstado());
        String estado =
                fallida
                        ? "FALLIDA"
                        : fin
                                ? errores > 0 ? "FINALIZADA_CON_ERRORES" : "FINALIZADA"
                                : "EN_PROCESO";
        boolean acabaDeFinalizar = fin && !fallida && !estado.equals(i.getEstado());
        importaciones.resumen(
                id,
                cantidades.getOrDefault("COMPLETO", 0L),
                errores,
                cantidades.getOrDefault("DUPLICADO", 0L),
                pendientes,
                estado,
                fallida ? i.getFinalizadaEn() : fin ? Instant.now() : null);
        if (acabaDeFinalizar) {
            LogNegocio.info(
                    log,
                    "Importación finalizada: importacionId={}, estado={}, completados={}, errores={}, duplicados={}",
                    id,
                    estado,
                    cantidades.getOrDefault("COMPLETO", 0L),
                    errores,
                    cantidades.getOrDefault("DUPLICADO", 0L));
        }
    }

    @Transactional
    public void fallar(UUID id) {
        importaciones.bloquear(id);
        importaciones.fallar(id, Instant.now());
        LogNegocio.info(log, "Importación finalizada: importacionId={}, estado=FALLIDA", id);
    }
}
