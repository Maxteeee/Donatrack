package ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion;

public interface IEstrategiaNotificacion {
    boolean enviar(Notificacion notificacion);
}
