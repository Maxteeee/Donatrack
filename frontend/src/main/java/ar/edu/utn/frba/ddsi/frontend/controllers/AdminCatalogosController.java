package ar.edu.utn.frba.ddsi.frontend.controllers;

import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CategoriaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CategoriaFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.ErrorResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaFormDTO;
import jakarta.validation.Valid;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tools.jackson.databind.ObjectMapper;

/**
 * Panel de administración del catálogo de categorías y subcategorías.
 *
 * <p>Las rutas viven bajo {@code /admin/**}, que el SecurityConfig del frontend ya restringe a
 * ADMINISTRADOR, y el servicio de donaciones vuelve a validar el rol en sus endpoints de escritura.
 * Hacen falta las dos capas: la del frontend evita que se vea la pantalla y la del microservicio
 * protege la API aunque se la invoque directo.
 *
 * <p>No hay acciones de borrado. El catálogo solo crece porque las subcategorías están
 * referenciadas por bienes, necesidades y donaciones ya registradas.
 */
@Controller
@RequestMapping("/admin/categorias")
public class AdminCatalogosController {

    private static final Logger log = LoggerFactory.getLogger(AdminCatalogosController.class);

    /**
     * Valores de los dos desplegables del formulario de subcategoría. Se replican acá en lugar de
     * pedirlos al backend para no sumar un endpoint que solo devuelve dos listas de strings; son
     * los mismos valores que los enums TipoBien y UnidadMedida del dominio del microservicio.
     */
    private static final List<String> TIPOS_DE_BIEN = List.of("SIMPLE", "PERECEDERO", "CON_ESTADO");

    private static final List<String> UNIDADES_DE_MEDIDA =
            List.of("KILOGRAMOS", "GRAMOS", "UNIDADES", "LITROS");

    private static final String ERROR_POR_DEFECTO = "No se pudo guardar el cambio en el catálogo.";

    private final DonacionesRestClient donacionesRestClient;
    private final ObjectMapper objectMapper;

    public AdminCatalogosController(
            DonacionesRestClient donacionesRestClient, ObjectMapper objectMapper) {
        this.donacionesRestClient = donacionesRestClient;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public String mostrarCatalogo(Model model) {
        model.asMap().putIfAbsent("nuevaCategoria", new CategoriaFormDTO());
        model.asMap().putIfAbsent("nuevaSubcategoria", new SubcategoriaFormDTO());
        model.addAttribute(
                "categorias",
                donacionesRestClient.obtenerCategorias().stream()
                        .sorted(Comparator.comparing(CategoriaDTO::nombre))
                        .toList());
        model.addAttribute(
                "subcategorias",
                donacionesRestClient.obtenerSubcategorias().stream()
                        .sorted(
                                Comparator.comparing(SubcategoriaDTO::categoriaNombre)
                                        .thenComparing(SubcategoriaDTO::nombre))
                        .toList());
        model.addAttribute("tiposBien", TIPOS_DE_BIEN);
        model.addAttribute("unidadesMedida", UNIDADES_DE_MEDIDA);
        model.addAttribute("cssAdicional", "admin.css");
        return "admin/categorias";
    }

    @PostMapping("/nueva")
    public String crearCategoria(
            @Valid @ModelAttribute("nuevaCategoria") CategoriaFormDTO form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return mostrarCatalogo(model);
        }
        try {
            donacionesRestClient.crearCategoria(form.getNombre().trim());
        } catch (RestClientException e) {
            return mostrarCatalogoConError(model, mensajeDeError(e));
        }
        redirectAttributes.addFlashAttribute("mensajeExito", "Categoría creada correctamente.");
        return "redirect:/admin/categorias";
    }

    /**
     * Renombra una categoría. Recibe un parámetro suelto y no un formulario ligado porque cada fila
     * de la tabla trae su propio formulario: ligar todas contra el mismo path de binding generaría
     * ids HTML repetidos en el documento.
     */
    @PostMapping("/{id}/editar")
    public String editarCategoria(
            @PathVariable Long id,
            @RequestParam String nombre,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (nombre == null || nombre.isBlank()) {
            return mostrarCatalogoConError(
                    model, "El nombre de la categoría no puede quedar vacío.");
        }
        try {
            donacionesRestClient.actualizarCategoria(id, nombre.trim());
        } catch (RestClientException e) {
            return mostrarCatalogoConError(model, mensajeDeError(e));
        }
        redirectAttributes.addFlashAttribute(
                "mensajeExito", "Categoría actualizada correctamente.");
        return "redirect:/admin/categorias";
    }

    @PostMapping("/subcategorias/nueva")
    public String crearSubcategoria(
            @Valid @ModelAttribute("nuevaSubcategoria") SubcategoriaFormDTO form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return mostrarCatalogo(model);
        }
        try {
            donacionesRestClient.crearSubcategoria(form);
        } catch (RestClientException e) {
            return mostrarCatalogoConError(model, mensajeDeError(e));
        }
        redirectAttributes.addFlashAttribute("mensajeExito", "Subcategoría creada correctamente.");
        return "redirect:/admin/categorias";
    }

    /**
     * La edición no manda la categoría: el servicio conserva la de la subcategoría, que es lo que
     * hace que las necesidades ya cargadas sigan apuntando a la clasificación correcta.
     */
    @PostMapping("/subcategorias/{id}/editar")
    public String editarSubcategoria(
            @PathVariable Long id,
            @RequestParam String nombre,
            @RequestParam String tipo,
            @RequestParam String unidad,
            Model model,
            RedirectAttributes redirectAttributes) {
        SubcategoriaFormDTO form = new SubcategoriaFormDTO();
        form.setNombre(nombre);
        form.setTipo(tipo);
        form.setUnidad(unidad);

        if (nombre == null || nombre.isBlank()) {
            return mostrarCatalogoConError(
                    model, "El nombre de la subcategoría no puede quedar vacío.");
        }
        if (tipo == null || tipo.isBlank() || unidad == null || unidad.isBlank()) {
            return mostrarCatalogoConError(
                    model, "Elegí el tipo de bien y la unidad de medida de la subcategoría.");
        }
        try {
            donacionesRestClient.actualizarSubcategoria(id, form);
        } catch (RestClientException e) {
            return mostrarCatalogoConError(model, mensajeDeError(e));
        }
        redirectAttributes.addFlashAttribute(
                "mensajeExito", "Subcategoría actualizada correctamente.");
        return "redirect:/admin/categorias";
    }

    /**
     * Repinta la pantalla conservando el formulario que el admin estaba usando, para que un rechazo
     * por nombre repetido no le haga recargar la página.
     */
    private String mostrarCatalogoConError(Model model, String mensaje) {
        mostrarCatalogo(model);
        model.addAttribute("mensajeError", mensaje);
        return "admin/categorias";
    }

    /**
     * El microservicio responde los rechazos de negocio con un {@code ErrorResponse} cuyo {@code
     * message} ya está redactado para el usuario final ("Ya existe una categoría con el
     * nombre..."). Se muestra ese texto en vez del mensaje crudo de la excepción HTTP, que además
     * del motivo real trae el status y la URL.
     */
    private String mensajeDeError(RestClientException e) {
        if (e instanceof HttpClientErrorException errorHttp) {
            String mensaje = mensajeDelBackend(errorHttp);
            log.debug(
                    "Donaciones rechazó la operación del catálogo: estado={}",
                    errorHttp.getStatusCode());
            return mensaje;
        }
        log.error("No se pudo guardar el cambio en el catálogo", e);
        return ERROR_POR_DEFECTO;
    }

    private String mensajeDelBackend(HttpClientErrorException e) {
        try {
            ErrorResponseDTO error =
                    objectMapper.readValue(e.getResponseBodyAsString(), ErrorResponseDTO.class);
            if (error != null && error.message() != null && !error.message().isBlank()) {
                return error.message();
            }
        } catch (RuntimeException eDeParseo) {
            log.debug(
                    "La respuesta de error de donaciones no pudo interpretarse: errorTipo={}",
                    eDeParseo.getClass().getSimpleName());
        }
        HttpStatusCode status = e.getStatusCode();
        return ERROR_POR_DEFECTO + " (HTTP " + status.value() + ")";
    }
}
