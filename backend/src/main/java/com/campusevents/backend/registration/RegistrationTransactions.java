package com.campusevents.backend.registration;

import java.util.function.Supplier;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.campusevents.registration.JdbcRegistrationRepository;

@Component
@Profile("b17-db")
public class RegistrationTransactions {
    private final TransactionTemplate transactions;
    private final JdbcRegistrationRepository registrations;

    public RegistrationTransactions(PlatformTransactionManager manager, JdbcRegistrationRepository registrations) {
        this.transactions = new TransactionTemplate(manager);
        this.registrations = registrations;
    }

    public <T> T forEvent(long eventId, Supplier<T> change) {
        return transactions.execute(status -> {
            registrations.lockEvent(eventId);
            return change.get();
        });
    }
}
