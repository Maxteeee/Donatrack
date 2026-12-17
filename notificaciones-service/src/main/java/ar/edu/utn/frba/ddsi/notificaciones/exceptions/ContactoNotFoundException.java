package ar.edu.utn.frba.ddsi.notificaciones.exceptions;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;

public class ContactoNotFoundException extends NotFoundException {
    public ContactoNotFoundException(TipoDestinatario tipo, Long id) {
        super("No se encontró un contacto para " + tipo + " con id externo: " + id);
    }
}
