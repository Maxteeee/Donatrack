package ar.edu.utn.frba.ddsi.frontend.models.enums;

public enum RolUsuario {
    DONANTE_HUMANO("Donante humano"),
    REPRESENTANTE_DONANTE_JURIDICO("Representante de donante jurídico"),
    REPRESENTANTE_ENTIDAD_BENEFICIARIA("Representante de entidad beneficiaria"),
    CHOFER("Chofer"),
    ADMINISTRADOR("Administrador");

    private final String nombreLegible;

    RolUsuario(String nombreLegible) {
        this.nombreLegible = nombreLegible;
    }

    public String nombreLegible() {
        return nombreLegible;
    }
}
