package ar.edu.utn.frba.ddsi.common.logging;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

class LogNegocioTest {
    private final Logger logger = mock(Logger.class);
    private final TransactionTemplate tx = new TransactionTemplate(new TransaccionesSinRecursos());

    @Test
    void sinTransaccionRegistraInmediatamente() {
        LogNegocio.info(logger, "Donación registrada: id={}", 42L);

        verify(logger).info("Donación registrada: id={}", new Object[] {42L});
    }

    @Test
    void registraSolamenteDespuesDelCommit() {
        tx.executeWithoutResult(
                status -> {
                    LogNegocio.info(logger, "Donación registrada: id={}", 42L);
                    verifyNoInteractions(logger);
                });

        verify(logger).info("Donación registrada: id={}", new Object[] {42L});
    }

    @Test
    void unaExcepcionRevierteLaOperacionSinAnunciarExito() {
        assertThrows(
                IllegalStateException.class,
                () ->
                        tx.executeWithoutResult(
                                status -> {
                                    LogNegocio.info(logger, "Donación registrada: id={}", 42L);
                                    throw new IllegalStateException("Falló la operación");
                                }));

        verifyNoInteractions(logger);
    }

    @Test
    void rollbackOnlyTampocoAnunciaExito() {
        tx.executeWithoutResult(
                status -> {
                    LogNegocio.info(logger, "Donación registrada: id={}", 42L);
                    status.setRollbackOnly();
                });

        verifyNoInteractions(logger);
    }

    /** Usa el ciclo real de sincronización de Spring sin abrir una base de datos. */
    private static class TransaccionesSinRecursos extends AbstractPlatformTransactionManager {
        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
            // No hay recursos externos; Spring administra la sincronización.
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            // La confirmación dispara los callbacks registrados por la aplicación.
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            // La reversión no debe emitir los mensajes de éxito.
        }
    }
}
