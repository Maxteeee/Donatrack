package ar.edu.utn.frba.ddsi.frontend.models.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Formulario de alta de una necesidad; los nombres coinciden con lo que acepta el servicio de
 * donaciones.
 */
public class NecesidadFormDTO {

    @NotBlank(message = "Elegí si la necesidad es recurrente o extraordinaria")
    @Pattern(regexp = "RECURRENTE|EXTRAORDINARIA", message = "Tipo de necesidad inválido")
    private String tipo;

    @NotNull(message = "Elegí una subcategoría")
    private Long subcategoriaId;

    @NotBlank(message = "Contá brevemente qué necesitás")
    @Size(max = 255, message = "La descripción no puede superar los 255 caracteres")
    private String descripcion;

    @NotNull(message = "Indicá la cantidad que necesitás")
    @Positive(message = "La cantidad debe ser mayor a cero")
    /**
     * BigDecimal y no Double: así el formulario vuelve a mostrar "60" y no "60.0" tras un error.
     */
    private BigDecimal cantidad;

    @Pattern(regexp = "DIA|SEMANA|MES|ANIO", message = "Período inválido")
    private String periodoTipo;

    @Positive(message = "El período debe ser mayor a cero")
    private Integer periodoCantidad;

    public boolean esRecurrente() {
        return "RECURRENTE".equals(tipo);
    }

    public boolean esExtraordinaria() {
        return "EXTRAORDINARIA".equals(tipo);
    }

    @AssertTrue(message = "Una necesidad recurrente necesita cada cuánto se repite")
    public boolean isPeriodoCompleto() {
        return !esRecurrente()
                || (periodoTipo != null && !periodoTipo.isBlank() && periodoCantidad != null);
    }

    /**
     * Las extraordinarias son de una sola vez: si el usuario igual cargó un período (los campos
     * están ocultos para ese tipo) se le avisa en lugar de descartarlo en silencio al enviar.
     */
    @AssertTrue(message = "Las necesidades extraordinarias no tienen periodo de repetición")
    public boolean isPeriodoSoloParaRecurrentes() {
        return !esExtraordinaria() || (periodoTipo == null && periodoCantidad == null);
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public Long getSubcategoriaId() {
        return subcategoriaId;
    }

    public void setSubcategoriaId(Long subcategoriaId) {
        this.subcategoriaId = subcategoriaId;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public void setCantidad(BigDecimal cantidad) {
        this.cantidad = cantidad;
    }

    public String getPeriodoTipo() {
        return periodoTipo;
    }

    public void setPeriodoTipo(String periodoTipo) {
        this.periodoTipo = (periodoTipo == null || periodoTipo.isBlank()) ? null : periodoTipo;
    }

    public Integer getPeriodoCantidad() {
        return periodoCantidad;
    }

    public void setPeriodoCantidad(Integer periodoCantidad) {
        this.periodoCantidad = periodoCantidad;
    }
}
