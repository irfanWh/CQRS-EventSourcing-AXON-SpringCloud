package ma.enset.cqrseventsourcingaxonspringcloud.projections;

import java.util.NoSuchElementException;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.AccountStatus;
import ma.enset.cqrseventsourcingaxonspringcloud.entities.*;
import ma.enset.cqrseventsourcingaxonspringcloud.events.*;
import ma.enset.cqrseventsourcingaxonspringcloud.repositories.*;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import ma.enset.cqrseventsourcingaxonspringcloud.queries.GetAccountStatementQuery;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.AccountOperationView;
import org.axonframework.config.ProcessingGroup;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-side projector. Tracking allows rebuilding projections from older events.
 * This class never issues commands or modifies the event-sourced aggregate.
 */
@Component
@ProcessingGroup("account-projections")
public class AccountEventHandler {
    private final AccountRepository accounts;
    private final AccountOperationRepository operations;
    private final QueryUpdateEmitter emitter;

    public AccountEventHandler(AccountRepository accounts, AccountOperationRepository operations,
                               QueryUpdateEmitter emitter) {
        this.accounts = accounts;
        this.operations = operations;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(AccountCreatedEvent event) {
        // Replaying an event cannot overwrite existing projection data.
        if (!accounts.existsById(event.accountId())) {
            accounts.save(new Account(event.accountId(), event.currency()));
        }
    }

    @EventHandler
    @Transactional
    public void on(AccountActivatedEvent event) {
        Account account = require(event.accountId());
        account.setStatus(AccountStatus.ACTIVATED);
        accounts.save(account);
    }

    @EventHandler
    @Transactional
    public void on(AccountStatusUpdatedEvent event) {
        Account account = require(event.accountId());
        account.setStatus(event.status());
        accounts.save(account);
    }

    @EventHandler
    @Transactional
    public void on(AccountCreditedEvent event) {
        if (operations.existsById(event.operationId())) return;
        Account account = require(event.accountId());
        account.credit(event.amount());
        accounts.save(account);
        AccountOperation saved = operations.save(new AccountOperation(event.operationId(), event.accountId(), event.amount(),
                OperationType.CREDIT, event.description(), event.occurredAt(), account.getBalance()));
        publishAfterCommit(saved);
    }

    @EventHandler
    @Transactional
    public void on(AccountDebitedEvent event) {
        if (operations.existsById(event.operationId())) return;
        Account account = require(event.accountId());
        account.debit(event.amount());
        accounts.save(account);
        AccountOperation saved = operations.save(new AccountOperation(event.operationId(), event.accountId(), event.amount(),
                OperationType.DEBIT, event.description(), event.occurredAt(), account.getBalance()));
        publishAfterCommit(saved);
    }

    /** Send a live update only once the JPA projection transaction is committed. */
    private void publishAfterCommit(AccountOperation operation) {
        AccountOperationView update = AccountOperationView.from(operation);
        Runnable publish = () -> emitter.emit(GetAccountStatementQuery.class,
                query -> query.accountId().equals(operation.getAccountId()), update);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { publish.run(); }
            });
        } else {
            publish.run();
        }
    }

    private Account require(String id) {
        return accounts.findById(id).orElseThrow(() ->
                new NoSuchElementException("Projection missing for account " + id));
    }
}
