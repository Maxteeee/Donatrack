package ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api;

// 422
public class BusinessRuleException extends DomainException {
    private final String campo;

    public BusinessRuleException(String message) {
        this(message, null);
    }

    public BusinessRuleException(String message, String campo) {
        super(message);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
