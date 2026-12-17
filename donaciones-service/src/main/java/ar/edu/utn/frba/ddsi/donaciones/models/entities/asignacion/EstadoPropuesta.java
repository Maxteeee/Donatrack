package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion;

public enum EstadoPropuesta {
    VALIDA, // visible al admin para que la use
    FINALIZADA, // ya fue usada por un administrador, que eligio alguna entidad de la propuesta
    INVALIDA // una necesidad cambio, entonces el batch debe regenerarla
}
