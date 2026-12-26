
package com.smartbill_backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class CashfreeWebhookTransactionWorker {

    private final TransactionTemplate transactionTemplate;

    public CashfreeWebhookTransactionWorker(
            PlatformTransactionManager transactionManager) {

        this.transactionTemplate =
                new TransactionTemplate(transactionManager);

        this.transactionTemplate.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );
    }

    public void execute(Runnable task) {

        if (task == null) {
            throw new IllegalArgumentException(
                    "Webhook processing task cannot be null"
            );
        }

        transactionTemplate.executeWithoutResult(
                status -> task.run()
        );
    }
}
