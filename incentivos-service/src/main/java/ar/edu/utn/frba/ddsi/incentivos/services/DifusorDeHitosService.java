package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.HitoAlcanzado;
import ar.edu.utn.frba.ddsi.incentivos.repositories.HitoAlcanzadoRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class DifusorDeHitosService {
    private final HitoAlcanzadoRepository hitoAlcanzadoRepository;
    private final DifusorDeHitosWorker difusorDeHitosWorker;
    private final TaskExecutor difusionExecutor;

    public DifusorDeHitosService(
            HitoAlcanzadoRepository hitoAlcanzadoRepository,
            DifusorDeHitosWorker difusorDeHitosWorker,
            @Qualifier("difusionHitosExecutor") TaskExecutor difusionExecutor) {
        this.hitoAlcanzadoRepository = hitoAlcanzadoRepository;
        this.difusorDeHitosWorker = difusorDeHitosWorker;
        this.difusionExecutor = difusionExecutor;
    }

    @Transactional
    public void notificarHitoAlcanzado(HitoAlcanzado hito) {
        hitoAlcanzadoRepository.save(hito);
        encolarDifusionAlConfirmarTransaccion();
    }

    @Scheduled(
            fixedDelayString = "${app.hitos.reintento-ms:30000}",
            initialDelayString = "${app.hitos.reintento-inicial-ms:30000}")
    public void reintentarHitosPendientes() {
        encolarDifusionAlConfirmarTransaccion();
    }

    private void encolarDifusionAlConfirmarTransaccion() {
        Runnable despachar =
                () -> difusionExecutor.execute(difusorDeHitosWorker::difundirPendientes);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            despachar.run();
                        }
                    });
        } else {
            despachar.run();
        }
    }
}
