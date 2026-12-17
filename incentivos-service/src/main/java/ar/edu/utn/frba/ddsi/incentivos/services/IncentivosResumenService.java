package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Perfil.IncentivosResumenMapper;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.IncentivosResumenResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.PerfilNotFoundException;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import ar.edu.utn.frba.ddsi.incentivos.repositories.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class IncentivosResumenService {

    private final PerfilRepository perfilRepository;
    private final MisionRepository misionRepository;
    private final InsigniaRepository insigniaRepository;
    private final CategoriaRepository categoriaRepository;
    private final IncentivosResumenMapper mapper;

    @Transactional(readOnly = true)
    public IncentivosResumenResponseDTO obtenerResumen(Long donanteId) {
        Perfil perfil =
                perfilRepository
                        .findByDonanteId(donanteId)
                        .orElseThrow(() -> new PerfilNotFoundException(donanteId));
        return mapper.toResponseDTO(
                perfil,
                misionRepository.findAllByOrderByIdAsc(),
                insigniaRepository.findAllByOrderByIdAsc(),
                categoriaRepository.findFirstByOrderByIdAsc().orElse(null));
    }
}
