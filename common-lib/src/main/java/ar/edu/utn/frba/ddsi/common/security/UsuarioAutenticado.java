package ar.edu.utn.frba.ddsi.common.security;

import java.util.List;

public record UsuarioAutenticado(Long id, String rol, List<String> permisos) {}
