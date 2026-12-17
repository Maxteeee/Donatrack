package ar.edu.utn.frba.ddsi.frontend.models.dto;

public class SeguimientoEventoDTO {
    private Long id;
    private Long donacionAsignadaId;
    private String hora;
    private String descripcion;

    public SeguimientoEventoDTO() {}

    public SeguimientoEventoDTO(Long id, Long donacionAsignadaId, String hora, String descripcion) {
        this.id = id;
        this.donacionAsignadaId = donacionAsignadaId;
        this.hora = hora;
        this.descripcion = descripcion;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDonacionAsignadaId() {
        return donacionAsignadaId;
    }

    public void setDonacionAsignadaId(Long donacionAsignadaId) {
        this.donacionAsignadaId = donacionAsignadaId;
    }

    public String getHora() {
        return hora;
    }

    public void setHora(String hora) {
        this.hora = hora;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}
