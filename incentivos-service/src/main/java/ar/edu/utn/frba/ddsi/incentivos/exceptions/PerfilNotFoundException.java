package ar.edu.utn.frba.ddsi.incentivos.exceptions;

import ar.edu.utn.frba.ddsi.incentivos.exceptions.domain.NotFoundException;

public class PerfilNotFoundException extends NotFoundException {
    public PerfilNotFoundException(Long id) {
        super("No se encontró perfil para el donante con id: " + id);
    }
}
