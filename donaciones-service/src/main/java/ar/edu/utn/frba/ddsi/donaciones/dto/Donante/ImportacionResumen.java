package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import java.time.Instant;
import java.util.UUID;

/** Proyección: no selecciona el archivo binario ni los datos personales de las filas. */
public interface ImportacionResumen {
    UUID getId();

    String getNombre();

    String getEstado();

    Instant getCreadaEn();

    Instant getFinalizadaEn();

    boolean isLecturaTerminada();

    long getUltimoRegistro();

    long getCompletos();

    long getErrores();

    long getDuplicados();

    long getPendientes();

    String getErrorGeneral();
}
