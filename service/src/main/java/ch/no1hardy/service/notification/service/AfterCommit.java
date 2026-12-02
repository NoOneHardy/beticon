package ch.no1hardy.service.notification.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class AfterCommit {
    private final TransactionTemplate outsideTransaction;

    AfterCommit(PlatformTransactionManager transactionManager) {
        outsideTransaction = new TransactionTemplate(transactionManager);
        // the committed transaction is still bound while the hook runs, and writes that join it are lost
        outsideTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_NOT_SUPPORTED);
    }

    public void run(Runnable action) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            action.run();
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                outsideTransaction.executeWithoutResult(status -> action.run());
            }
        });
    }
}
