package com.lms.shared.infrastructure;

import com.lms.shared.application.UnitOfWork;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

@Component
class SpringUnitOfWork implements UnitOfWork {

    private final TransactionTemplate transaction;

    SpringUnitOfWork(PlatformTransactionManager transactionManager) {
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public <T> T execute(Supplier<T> work) {
        return transaction.execute(status -> work.get());
    }
}
