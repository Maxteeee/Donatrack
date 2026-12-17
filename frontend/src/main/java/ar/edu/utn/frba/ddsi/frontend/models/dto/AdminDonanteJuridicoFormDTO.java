package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.ArrayList;
import java.util.List;

public class AdminDonanteJuridicoFormDTO {

    @NotBlank(message = "El tipo de documento es obligatorio")
    private String tipoDocumento;

    @NotBlank(message = "El número de documento es obligatorio")
    private String documento;

    @NotBlank(message = "La razón social es obligatoria")
    private String razonSocial;

    private String rubro;

    @NotBlank(message = "El tipo de organización es obligatorio")
    private String tipoJuridico;

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(message = "Ingresá un correo electrónico válido")
    private String email;

    private String telefono;

    @NotBlank(message = "La calle es obligatoria")
    private String calle;

    @NotBlank(message = "La altura es obligatoria")
    private String altura;

    @NotBlank(message = "La ciudad es obligatoria")
    private String ciudad;

    @NotBlank(message = "La provincia es obligatoria")
    private String provincia;

    @Valid
    @NotEmpty(message = "Cargá al menos un representante")
    private List<AdminRepresentanteFormDTO> representantes;

    public
    AdminDonanteJuridicoFormDTO() { // renderiza con una tarj ed representante, las demas se pueden
        // agregar
        this.representantes = new ArrayList<>();
        this.representantes.add(new AdminRepresentanteFormDTO());
    }

    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public void setTipoDocumento(String tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getRubro() {
        return rubro;
    }

    public void setRubro(String rubro) {
        this.rubro = rubro;
    }

    public String getTipoJuridico() {
        return tipoJuridico;
    }

    public void setTipoJuridico(String tipoJuridico) {
        this.tipoJuridico = tipoJuridico;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getCalle() {
        return calle;
    }

    public void setCalle(String calle) {
        this.calle = calle;
    }

    public String getAltura() {
        return altura;
    }

    public void setAltura(String altura) {
        this.altura = altura;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getProvincia() {
        return provincia;
    }

    public void setProvincia(String provincia) {
        this.provincia = provincia;
    }

    public List<AdminRepresentanteFormDTO> getRepresentantes() {
        return representantes;
    }

    public void setRepresentantes(List<AdminRepresentanteFormDTO> representantes) {
        this.representantes = representantes;
    }
}
