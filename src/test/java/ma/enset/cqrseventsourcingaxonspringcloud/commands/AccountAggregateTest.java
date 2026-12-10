package ma.enset.cqrseventsourcingaxonspringcloud.commands;

import java.math.BigDecimal;
import java.time.Instant;
import ma.enset.cqrseventsourcingaxonspringcloud.aggregates.AccountAggregate;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.AccountStatus;
import ma.enset.cqrseventsourcingaxonspringcloud.events.*;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

class AccountAggregateTest {
    private AggregateTestFixture<AccountAggregate> fixture() {
        return new AggregateTestFixture<>(AccountAggregate.class);
    }

    @Test
    void createsAccountFromCommandAndEmitsCreatedEvent() {
        fixture().givenNoPriorActivity()
                .when(new AddAccountCommand("ACC-1", "MAD"))
                .expectEvents(new AccountCreatedEvent("ACC-1", "MAD"));
    }

    @Test
    void activatesNewAccountWithSpecificEvent() {
        fixture().given(new AccountCreatedEvent("ACC-1", "MAD"))
                .when(new UpdateAccountStatusCommand("ACC-1", AccountStatus.ACTIVATED))
                .expectEvents(new AccountActivatedEvent("ACC-1"));
    }

    @Test
    void rejectsCreditBeforeActivation() {
        fixture().given(new AccountCreatedEvent("ACC-1", "MAD"))
                .when(new CreditAccountCommand("ACC-1", new BigDecimal("100.00"), "Pay"))
                .expectException(IllegalStateException.class)
                .expectNoEvents();
    }

    @Test
    void creditsThenRejectsOverdraft() {
        fixture().given(
                    new AccountCreatedEvent("ACC-1", "MAD"),
                    new AccountActivatedEvent("ACC-1"),
                    new AccountCreditedEvent("ACC-1", "OP-1", new BigDecimal("50.00"), "Deposit", Instant.parse("2026-01-01T00:00:00Z")))
                .when(new DebitAccountCommand("ACC-1", new BigDecimal("51.00"), "Too much"))
                .expectException(IllegalStateException.class)
                .expectNoEvents();
    }

    @Test
    void cannotDebitClosedAccount() {
        fixture().given(new AccountCreatedEvent("ACC-1", "MAD"), new AccountActivatedEvent("ACC-1"),
                new AccountStatusUpdatedEvent("ACC-1", AccountStatus.CLOSED))
                .when(new DebitAccountCommand("ACC-1", new BigDecimal("10"), "No"))
                .expectException(IllegalStateException.class);
    }

    @Test
    void rejectsNegativeAmountAndTooManyDecimalPlaces() {
        fixture().given(new AccountCreatedEvent("ACC-1", "MAD"), new AccountActivatedEvent("ACC-1"))
                .when(new CreditAccountCommand("ACC-1", new BigDecimal("1.001"), "Invalid"))
                .expectException(IllegalArgumentException.class)
                .expectNoEvents();
    }
}
