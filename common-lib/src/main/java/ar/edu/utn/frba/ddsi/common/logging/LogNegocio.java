package ar.edu.utn.frba.ddsi.common.logging;

import org.slf4j.Logger;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Registra éxitos locales después del commit; no anuncia resultados de transacciones revertidas.
 */
public final class LogNegocio {
    private LogNegocio() {}

    /** Pasar valores escalares, no entidades mutables ni datos personales. */
    public static void info(Logger logger, String mensaje, Object... argumentos) {
        Object[] valores = argumentos.clone();
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            logger.info(mensaje, valores);
                        }
                    });
        } else {
            logger.info(mensaje, valores);
        }
    }
}
