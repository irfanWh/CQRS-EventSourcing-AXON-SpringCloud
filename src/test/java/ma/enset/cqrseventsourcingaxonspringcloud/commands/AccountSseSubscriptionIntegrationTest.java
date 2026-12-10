package ma.enset.cqrseventsourcingaxonspringcloud.commands;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CompletableFuture;

import ma.enset.cqrseventsourcingaxonspringcloud.dto.*;
import ma.enset.cqrseventsourcingaxonspringcloud.queries.GetAccountStatementQuery;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.axonframework.queryhandling.SubscriptionQueryResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AccountSseSubscriptionIntegrationTest {
    @Autowired CommandGateway commands;
    @Autowired QueryGateway queries;

    @Test
    @Timeout(35)
    void subscriptionQueryEmitsCommittedCreditEvent() throws Exception {
        String id = UUID.randomUUID().toString();
        commands.sendAndWait(new AddAccountCommand(id, "MAD"));
        commands.sendAndWait(new UpdateAccountStatusCommand(id, AccountStatus.ACTIVATED));

        // Query-side replay/projection is asynchronous.
        AccountStatement projected = null;
        for (int i = 0; i < 100; i++) {
            try {
                projected = queries.query(new GetAccountStatementQuery(id),
                        ResponseTypes.instanceOf(AccountStatement.class)).get(3, TimeUnit.SECONDS);
                if (projected != null) break;
            } catch (Exception ignored) {
                // The read projection may not exist yet.
            }
            Thread.sleep(100);
        }
        assertNotNull(projected, "Account projection must be ready before SSE subscription");

        SubscriptionQueryResult<AccountStatement, AccountOperationView> subscription =
                queries.subscriptionQuery(new GetAccountStatementQuery(id),
                        ResponseTypes.instanceOf(AccountStatement.class),
                        ResponseTypes.instanceOf(AccountOperationView.class));
        try {
            assertEquals(id, subscription.initialResult().block(Duration.ofSeconds(8)).account().id());
            CompletableFuture<AccountOperationView> update = subscription.updates().next().toFuture();
            commands.sendAndWait(new CreditAccountCommand(id, new BigDecimal("45.20"), "Real-time SSE test"));
            AccountOperationView operation = update.get(14, TimeUnit.SECONDS);
            assertEquals(id, operation.accountId());
            assertEquals("CREDIT", operation.type().name());
            assertEquals(0, operation.amount().compareTo(new BigDecimal("45.20")));
        } finally {
            subscription.close();
        }
    }
}
