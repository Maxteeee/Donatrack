package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.ContactoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ContactosLoteService {
    private final ContactoRepository contactos;
    private final TransactionTemplate tx;

    public ContactosLoteService(ContactoRepository contactos, PlatformTransactionManager manager) {
        this.contactos = contactos;
        this.tx = new TransactionTemplate(manager);
        this.tx.setPropagationBehavior(
                org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public List<Lotes.Resultado> sincronizar(List<Lotes.Contacto> registros) {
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
                                    Lotes.requerir(
                                            r.email() != null
                                                    && r.email().length() <= 255
                                                    && r.email()
                                                            .matches(
                                                                    "[^\\s@]+@[^\\s@]+\\.[^\\s@]+"));
                                    String huella =
                                            Lotes.huella(r.donanteId(), r.nombre(), r.email());
                                    var anterior = contactos.findByImportacionClave(r.clave());
                                    if (anterior.isPresent()) {
                                        Lotes.requerir(
                                                huella.equals(
                                                        anterior.get().getImportacionHuella()));
                                        return Lotes.Resultado.ok(r.clave(), null);
                                    }
                                    Contacto c =
                                            contactos
                                                    .findByDestinatarioTipoAndDestinatarioId(
                                                            TipoDestinatario.DONANTE, r.donanteId())
                                                    .orElseGet(
                                                            () ->
                                                                    new Contacto(
                                                                            TipoDestinatario
                                                                                    .DONANTE,
                                                                            r.donanteId(),
                                                                            r.nombre(),
                                                                            TipoMedio.EMAIL,
                                                                            r.email()));
                                    Lotes.requerir(
                                            c.getImportacionClave() == null
                                                    || c.getImportacionClave().equals(r.clave()));
                                    c.actualizarDatos(r.nombre(), TipoMedio.EMAIL, r.email());
                                    c.setImportacionClave(r.clave());
                                    c.setImportacionHuella(huella);
                                    contactos.saveAndFlush(c);
                                    return Lotes.Resultado.ok(r.clave(), null);
                                }));
    }
}
