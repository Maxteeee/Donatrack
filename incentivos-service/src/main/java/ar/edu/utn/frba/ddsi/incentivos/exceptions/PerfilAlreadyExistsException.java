package ar.edu.utn.frba.ddsi.incentivos.exceptions;

import ar.edu.utn.frba.ddsi.incentivos.exceptions.domain.ValidationException;

public class PerfilAlreadyExistsException extends ValidationException {
    public PerfilAlreadyExistsException(Long id) {
        super("Ya existe un perfil registrado para el donante con ID: " + id);
    }
}
