package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Config.ActualizarAsignacionConfigRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Config.AsignacionConfigDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.config.ParametroConfig;
import ar.edu.utn.frba.ddsi.donaciones.repositories.ParametroConfigRepository;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AsignacionConfigService {

    public static final String PESO_TEXTUAL = "asignacion.compatibilidad.peso_textual";
    public static final String PESO_VOLUMEN = "asignacion.compatibilidad.peso_volumen";
    public static final String PESO_TIPO = "asignacion.compatibilidad.peso_tipo";
    public static final String FACTOR_SUAVIZADO = "asignacion.prioridad.factor_suavizado";
    public static final String MAX_ENTIDADES = "asignacion.ranking.max_entidades";
    public static final String PUNTAJE_EXTRAORDINARIA = "asignacion.regla.puntaje_extraordinaria";
    public static final String PUNTAJE_RECURRENTE = "asignacion.regla.puntaje_recurrente";

    public static final Map<String, String> DEFAULTS =
            Map.of(
                    PESO_TEXTUAL, "0.4",
                    PESO_VOLUMEN, "0.4",
                    PESO_TIPO, "0.2",
                    FACTOR_SUAVIZADO, "0.1",
                    MAX_ENTIDADES, "10",
                    PUNTAJE_EXTRAORDINARIA, "1.0",
                    PUNTAJE_RECURRENTE, "0.5");

    private static final Map<String, String> DESCRIPCIONES =
            Map.of(
                    PESO_TEXTUAL, "Peso de la regla textual en compatibilidad semantica",
                    PESO_VOLUMEN,
                            "Peso de la regla de cobertura de volumen en compatibilidad semantica",
                    PESO_TIPO, "Peso de la regla de tipo de necesidad en compatibilidad semantica",
                    FACTOR_SUAVIZADO,
                            "Factor de suavizado del algoritmo de prioridad a subatendidos",
                    MAX_ENTIDADES, "Cantidad maxima de entidades por ranking",
                    PUNTAJE_EXTRAORDINARIA, "Puntaje para necesidades extraordinarias",
                    PUNTAJE_RECURRENTE, "Puntaje para necesidades recurrentes");

    private final ParametroConfigRepository repository;

    public AsignacionConfigService(ParametroConfigRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public AsignacionConfigDTO obtenerConfiguracion() {
        return new AsignacionConfigDTO(
                getDouble(PESO_TEXTUAL),
                getDouble(PESO_VOLUMEN),
                getDouble(PESO_TIPO),
                getDouble(FACTOR_SUAVIZADO),
                getInt(MAX_ENTIDADES),
                getDouble(PUNTAJE_EXTRAORDINARIA),
                getDouble(PUNTAJE_RECURRENTE));
    }

    @Transactional
    public AsignacionConfigDTO actualizarConfiguracion(ActualizarAsignacionConfigRequestDTO dto) {
        validarPesos(dto.pesoTextual(), dto.pesoVolumen(), dto.pesoTipo());
        if (dto.factorSuavizado() <= 0) {
            throw new BusinessRuleException("El factor de suavizado debe ser mayor a 0");
        }
        if (dto.puntajeExtraordinaria() < 0 || dto.puntajeRecurrente() < 0) {
            throw new BusinessRuleException("Los puntajes no pueden ser negativos");
        }

        guardar(PESO_TEXTUAL, String.valueOf(dto.pesoTextual()));
        guardar(PESO_VOLUMEN, String.valueOf(dto.pesoVolumen()));
        guardar(PESO_TIPO, String.valueOf(dto.pesoTipo()));
        guardar(FACTOR_SUAVIZADO, String.valueOf(dto.factorSuavizado()));
        guardar(MAX_ENTIDADES, String.valueOf(dto.maxEntidades()));
        guardar(PUNTAJE_EXTRAORDINARIA, String.valueOf(dto.puntajeExtraordinaria()));
        guardar(PUNTAJE_RECURRENTE, String.valueOf(dto.puntajeRecurrente()));

        return obtenerConfiguracion();
    }

    @Transactional(readOnly = true)
    public double getDouble(String clave) {
        String raw =
                repository
                        .findById(clave)
                        .map(ParametroConfig::getValor)
                        .orElse(DEFAULTS.get(clave));
        if (raw == null) throw new BusinessRuleException("Parametro desconocido: " + clave);
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw new BusinessRuleException("Valor invalido para " + clave + ": " + raw);
        }
    }

    @Transactional(readOnly = true)
    public int getInt(String clave) {
        String raw =
                repository
                        .findById(clave)
                        .map(ParametroConfig::getValor)
                        .orElse(DEFAULTS.get(clave));
        if (raw == null) throw new BusinessRuleException("Parametro desconocido: " + clave);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new BusinessRuleException("Valor invalido para " + clave + ": " + raw);
        }
    }

    private void guardar(String clave, String valor) {
        ParametroConfig parametro =
                repository
                        .findById(clave)
                        .orElseGet(
                                () -> new ParametroConfig(clave, valor, DESCRIPCIONES.get(clave)));
        parametro.setValor(valor);
        repository.save(parametro);
    }

    private void validarPesos(double textual, double volumen, double tipo) {
        double suma = textual + volumen + tipo;
        if (Math.abs(suma - 1.0) > 0.001) {
            throw new BusinessRuleException("La suma de los pesos debe ser 1");
        }
    }
}
