package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.MedioContacto;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.MedioContactoRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MedioContactoService {

    private final MedioContactoRepository medioContactoRepository;

    public MedioContactoService(MedioContactoRepository medioContactoRepository) {
        this.medioContactoRepository = medioContactoRepository;
    }

    @Transactional
    public MedioContacto registrar(MedioContacto medio) {
        return medioContactoRepository.save(medio);
    }

    @Transactional(readOnly = true)
    public Optional<MedioContacto> buscarPorId(Long id) {
        return medioContactoRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<MedioContacto> listarTodos() {
        return medioContactoRepository.findAll();
    }
}
