package ar.edu.utn.frba.ddsi.frontend.menu;

/**
 * Representa una opción de navegación de la sidebar.
 *
 * @param label texto visible (ej: "Mis donaciones")
 * @param url ruta interna a la que apunta (ej: "/donante/mis-donaciones")
 * @param icon clase de Bootstrap Icons a usar (ej: "bi-box-seam")
 */
public record MenuItem(String label, String url, String icon) {}
