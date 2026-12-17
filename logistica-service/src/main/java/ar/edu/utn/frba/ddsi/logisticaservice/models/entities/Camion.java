package ar.edu.utn.frba.ddsi.logisticaservice.models.entities;

import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.*;
import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity("camiones")
public class Camion {

    @Id private String id; // Se mantiene String para compatibilidad con servicio externo de routing
    private String patente;
    private Double volumen;
    private Double altura;
    private Double capacidadCarga;
    private String choferId;
    private String rutaActualId;
    private boolean rutaIniciada;

    public Camion(String patente, Double volumen, Double altura, Double capacidadCarga) {
        validarDatosBasicos(patente, volumen, altura, capacidadCarga);
        this.patente = patente;
        this.volumen = volumen;
        this.altura = altura;
        this.capacidadCarga = capacidadCarga;
    }

    // Validacion usada para el PUT
    public void actualizarDatos(
            String patente, Double volumen, Double altura, Double capacidadCarga) {
        if (this.rutaActualId != null) {
            throw new CamionEnRutaException("modificar los datos de");
        }
        validarDatosBasicos(patente, volumen, altura, capacidadCarga);

        this.patente = patente;
        this.volumen = volumen;
        this.altura = altura;
        this.capacidadCarga = capacidadCarga;
    }

    public void asignarRuta(Ruta nuevaRuta) {
        if (nuevaRuta == null) {
            throw new DatosInvalidosException("La ruta a asignar no puede ser nula");
        }
        if (this.rutaActualId != null) {
            throw new CamionEnRutaException("asignar una nueva ruta a");
        }
        this.rutaActualId = nuevaRuta.getId();
    }

    public void finalizarRutaActual() {
        if (this.rutaActualId == null) {
            throw new DatosInvalidosException(
                    "El camión no tiene ninguna ruta asignada para finalizar");
        }

        this.rutaActualId = null;
        this.rutaIniciada = false;
    }

    public void iniciarRutaActual() {
        if (this.rutaActualId == null) {
            throw new DatosInvalidosException("El camión no tiene una ruta asignada para iniciar");
        }
        if (this.rutaIniciada) {
            throw new DatosInvalidosException("La ruta del camión ya fue iniciada");
        }
        this.rutaIniciada = true;
    }

    private void validarDatosBasicos(
            String patente, Double volumen, Double altura, Double capacidadCarga) {
        if (patente == null || patente.isBlank()) {
            throw new DatosInvalidosException("La patente es obligatoria");
        }
        if (volumen == null || volumen <= 0) {
            throw new DatosInvalidosException("El volumen debe ser mayor a 0");
        }
        if (altura == null || altura <= 0) {
            throw new DatosInvalidosException("La altura debe ser mayor a 0");
        }
        if (capacidadCarga == null || capacidadCarga <= 0) {
            throw new DatosInvalidosException("La capacidad de carga debe ser mayor a 0");
        }
    }
}
