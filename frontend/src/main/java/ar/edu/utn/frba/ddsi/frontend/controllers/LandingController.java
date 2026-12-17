package ar.edu.utn.frba.ddsi.frontend.controllers;

import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EntregaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EstadisticasDTO;
import ar.edu.utn.frba.ddsi.frontend.services.MapaEntregasService;
import java.util.List;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tools.jackson.databind.ObjectMapper;

/**
 * La landing es pública y se alimenta de los dos backends: si alguno no responde, la sección
 * afectada sale vacía y se registra el motivo, en lugar de cortar la página.
 */
@Controller
public class LandingController {

    private static final Logger log = LoggerFactory.getLogger(LandingController.class);

    private final DonacionesRestClient donacionesRestClient;
    private final LogisticaRestClient logisticaRestClient;
    private final ObjectMapper objectMapper;
    private final MapaEntregasService mapaService;

    public LandingController(
            DonacionesRestClient donacionesRestClient,
            LogisticaRestClient logisticaRestClient,
            ObjectMapper objectMapper,
            MapaEntregasService mapaService) {
        this.mapaService = mapaService;
        this.donacionesRestClient = donacionesRestClient;
        this.logisticaRestClient = logisticaRestClient;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/")
    public String landing(Model model) {
        model.addAttribute(
                "estadisticas",
                conRespaldo(
                        donacionesRestClient::obtenerEstadisticas,
                        new EstadisticasDTO(0, 0),
                        "las estadísticas"));
        try {
            model.addAttribute(
                    "donacionesDestacadas", donacionesRestClient.obtenerDonacionesDestacadas());
        } catch (RuntimeException ex) {
            log.warn(
                    "La landing no pudo cargar las donaciones destacadas: errorTipo={}",
                    ex.getClass().getSimpleName());
            model.addAttribute("donacionesDestacadas", List.of());
            model.addAttribute("errorDestacadas", true);
        }
        List<EntregaDTO> entregas;
        boolean disponible = true;
        try {
            entregas = logisticaRestClient.obtenerEntregasEntregadas();
        } catch (RuntimeException ex) {
            log.warn(
                    "La landing no pudo cargar las entregas: errorTipo={}",
                    ex.getClass().getSimpleName());
            entregas = List.of();
            disponible = false;
        }
        model.addAttribute("entregas", entregas);
        model.addAttribute(
                "entregasMapaJson",
                objectMapper.writeValueAsString(mapaService.construir(entregas, disponible)));
        return "landing/landing";
    }

    @GetMapping("/info-legal")
    public String infoLegal() {
        return "landing/info-legal";
    }

    @GetMapping("/entregas-entregadas")
    public String entregasEntregadas(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "4") int size,
            Model model) {

        List<EntregaDTO> todas =
                conRespaldo(
                        logisticaRestClient::obtenerEntregasEntregadas,
                        List.<EntregaDTO>of(),
                        "las entregas");
        int totalElements = todas.size();
        int totalPages = (int) Math.ceil((double) totalElements / size);
        if (page < 0) page = 0;
        if (page >= totalPages && totalPages > 0) page = totalPages - 1;

        int from = page * size;
        int to = Math.min(from + size, totalElements);
        var paginadas = (from < totalElements) ? todas.subList(from, to) : List.<EntregaDTO>of();

        model.addAttribute("entregas", paginadas);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", totalPages);
        return "landing/entregas-entregadas";
    }

    private <T> T conRespaldo(Supplier<T> fuente, T valorDeRespaldo, String seccion) {
        try {
            return fuente.get();
        } catch (RuntimeException ex) {
            log.warn(
                    "La landing no pudo cargar {}: errorTipo={}",
                    seccion,
                    ex.getClass().getSimpleName());
            return valorDeRespaldo;
        }
    }
}
