package ar.edu.utn.frba.ddsi.donaciones.services.ports;

public interface AutenticacionPort {

    Long crearUsuario(String email, String contrasena, String rol);

    void activarUsuario(Long usuarioAuthId);

    void eliminarUsuario(Long usuarioAuthId);
}
