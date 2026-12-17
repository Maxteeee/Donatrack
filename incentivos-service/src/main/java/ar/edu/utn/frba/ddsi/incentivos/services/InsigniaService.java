package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.dto.requests.InsigniaRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.InsigniaResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.repositories.InsigniaRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InsigniaService {

    private final InsigniaRepository insigniaRepository;

    public InsigniaService(InsigniaRepository insigniaRepository) {
        this.insigniaRepository = insigniaRepository;
    }

    public List<InsigniaResponseDTO> obtenerTodasLasInsignias() {
        return insigniaRepository.findAll().stream().map(this::mapearAInsigniaResponse).toList();
    }

    @Transactional
    public InsigniaResponseDTO crearInsignia(InsigniaRequestDTO dto) {
        Insignia nueva = new Insignia(dto.imagen(), dto.textoDescriptivo());
        Insignia guardada = insigniaRepository.save(nueva);
        return mapearAInsigniaResponse(guardada);
    }

    public InsigniaResponseDTO obtenerInsigniaPorId(Long id) {
        Insignia insignia =
                insigniaRepository
                        .findById(id)
                        .orElseThrow(() -> new RuntimeException("Insignia no encontrada"));
        return mapearAInsigniaResponse(insignia);
    }

    @Transactional
    public InsigniaResponseDTO actualizarInsignia(Long id, InsigniaRequestDTO dto) {
        Insignia existente =
                insigniaRepository
                        .findById(id)
                        .orElseThrow(() -> new RuntimeException("Insignia no encontrada"));

        existente.setImagen(dto.imagen());
        existente.setTextoDescriptivo(dto.textoDescriptivo());

        return mapearAInsigniaResponse(insigniaRepository.save(existente));
    }

    @Transactional
    public void eliminarInsignia(Long id) {
        insigniaRepository.deleteById(id);
    }

    private InsigniaResponseDTO mapearAInsigniaResponse(Insignia insignia) {
        return new InsigniaResponseDTO(
                insignia.getId(), insignia.getImagen(), insignia.getTextoDescriptivo());
    }
}
