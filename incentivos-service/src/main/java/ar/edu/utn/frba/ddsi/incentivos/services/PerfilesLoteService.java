package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import ar.edu.utn.frba.ddsi.incentivos.repositories.PerfilRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PerfilesLoteService {
    private final PerfilRepository perfiles;
    private final CategoriaService categorias;
    private final TransactionTemplate tx;

    public PerfilesLoteService(
            PerfilRepository perfiles,
            CategoriaService categorias,
            PlatformTransactionManager manager) {
        this.perfiles = perfiles;
        this.categorias = categorias;
        this.tx = new TransactionTemplate(manager);
        this.tx.setPropagationBehavior(
                org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public List<Lotes.Resultado> crear(List<Lotes.Perfil> registros) {
        return Lotes.procesar(
                registros,
                r ->
                        tx.execute(
                                status -> {
                                    Lotes.requerir(r.donanteId() != null && r.donanteId() > 0);
                                    Lotes.requerir(
                                            r.nombre() != null
                                                    && !r.nombre().isBlank()
                                                    && r.nombre().length() <= 255);
                                    String huella = Lotes.huella(r.donanteId(), r.nombre());
                                    var anterior = perfiles.findByImportacionClave(r.clave());
                                    if (anterior.isPresent()) {
                                        Lotes.requerir(
                                                huella.equals(
                                                        anterior.get().getImportacionHuella()));
                                        return Lotes.Resultado.ok(r.clave(), null);
                                    }
                                    Perfil p =
                                            perfiles.findByDonanteId(r.donanteId())
                                                    .orElseGet(
                                                            () ->
                                                                    new Perfil(
                                                                            r.donanteId(),
                                                                            categorias
                                                                                    .obtenerPrimerCategoria(),
                                                                            r.nombre()));
                                    Lotes.requerir(
                                            p.getNombre().equals(r.nombre())
                                                    && (p.getImportacionClave() == null
                                                            || p.getImportacionClave()
                                                                    .equals(r.clave())));
                                    p.setImportacionClave(r.clave());
                                    p.setImportacionHuella(huella);
                                    perfiles.saveAndFlush(p);
                                    return Lotes.Resultado.ok(r.clave(), null);
                                }));
    }
}
