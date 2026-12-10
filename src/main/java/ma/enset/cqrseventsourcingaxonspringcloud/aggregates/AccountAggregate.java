package ma.enset.cqrseventsourcingaxonspringcloud.aggregates;

import java.math.BigDecimal;
import java.util.Currency;
import java.time.Instant;
import java.util.UUID;
import ma.enset.cqrseventsourcingaxonspringcloud.commands.*;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.AccountStatus;
import ma.enset.cqrseventsourcingaxonspringcloud.events.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

/**
 * Write model: decisions validate invariants; only EventSourcingHandlers evolve state.
 * Event messages form the authoritative sequence, not the JPA query projection.
 */
@Aggregate
public class AccountAggregate {
    // JPA projection stores DECIMAL(19,2). Each operation is limited to 14 integer digits.
    private static final BigDecimal MAX_BALANCE = new BigDecimal("99999999999999999.99");
    @AggregateIdentifier
    private String accountId;
    private String currency;
    private BigDecimal balance;
    private AccountStatus status;

    protected AccountAggregate() { /* required for event replay */ }

    @CommandHandler
    public AccountAggregate(AddAccountCommand command) {
        if (command.accountId() == null || command.accountId().isBlank())
            throw new IllegalArgumentException("Account identifier is required");
        if (command.currency() == null || !command.currency().matches("[A-Z]{3}"))
            throw new IllegalArgumentException("Invalid currency");
        try {
            Currency.getInstance(command.currency());
        } catch (IllegalArgumentException invalidCurrency) {
            throw new IllegalArgumentException("Currency must be a valid ISO 4217 code", invalidCurrency);
        }
        apply(new AccountCreatedEvent(command.accountId(), command.currency()));
    }

    @CommandHandler
    public void handle(UpdateAccountStatusCommand command) {
        AccountStatus next = command.status();
        if (next == null) throw new IllegalArgumentException("Status is required");
        if (status == AccountStatus.CLOSED) throw new IllegalStateException("Closed account is final");
        if (next == status) throw new IllegalArgumentException("Account already has that status");
        if (next == AccountStatus.CREATED) throw new IllegalArgumentException("Cannot return to CREATED");
        if (status == AccountStatus.CREATED && next != AccountStatus.ACTIVATED)
            throw new IllegalStateException("Account must be activated first");
        if (next == AccountStatus.CLOSED && balance.signum() != 0)
            throw new IllegalStateException("Account must have a zero balance before closing");
        if (next == AccountStatus.ACTIVATED)
            apply(new AccountActivatedEvent(accountId));
        else
            apply(new AccountStatusUpdatedEvent(accountId, next));
    }

    @CommandHandler
    public void handle(CreditAccountCommand command) {
        requireActive();
        requireValidAmount(command.amount());
        requireDescription(command.description());
        if (balance.add(command.amount()).compareTo(MAX_BALANCE) > 0)
            throw new IllegalStateException("Account balance would exceed the storage limit");
        apply(new AccountCreditedEvent(accountId, UUID.randomUUID().toString(),
                command.amount(), command.description().trim(), Instant.now()));
    }

    @CommandHandler
    public void handle(DebitAccountCommand command) {
        requireActive();
        requireValidAmount(command.amount());
        requireDescription(command.description());
        if (balance.compareTo(command.amount()) < 0)
            throw new IllegalStateException("Insufficient funds");
        apply(new AccountDebitedEvent(accountId, UUID.randomUUID().toString(),
                command.amount(), command.description().trim(), Instant.now()));
    }

    private void requireActive() {
        if (status != AccountStatus.ACTIVATED)
            throw new IllegalStateException("Only activated accounts can be credited or debited");
    }

    private static void requireValidAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2 ||
                amount.precision() - amount.scale() > 14)
            throw new IllegalArgumentException("Amount must be positive with at most two decimals and 14 integer digits");
    }

    private static void requireDescription(String description) {
        if (description == null || description.isBlank() || description.strip().length() > 255)
            throw new IllegalArgumentException("Operation description must contain 1 to 255 characters");
    }

    @EventSourcingHandler
    public void on(AccountCreatedEvent event) {
        this.accountId = event.accountId();
        this.currency = event.currency();
        this.balance = BigDecimal.ZERO;
        this.status = AccountStatus.CREATED;
    }

    @EventSourcingHandler
    public void on(AccountActivatedEvent event) {
        this.status = AccountStatus.ACTIVATED;
    }

    @EventSourcingHandler
    public void on(AccountStatusUpdatedEvent event) {
        this.status = event.status();
    }

    @EventSourcingHandler
    public void on(AccountCreditedEvent event) {
        this.balance = this.balance.add(event.amount());
    }

    @EventSourcingHandler
    public void on(AccountDebitedEvent event) {
        this.balance = this.balance.subtract(event.amount());
    }
}
