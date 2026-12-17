package ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api;

// 404
public class NotFoundException extends DomainException {
    private final String campo;

    public NotFoundException(String message) {
        this(message, null);
    }

    public NotFoundException(String message, String campo) {
        super(message);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
