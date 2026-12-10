package ma.enset.cqrseventsourcingaxonspringcloud.commands;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.*;
import ma.enset.cqrseventsourcingaxonspringcloud.queries.GetAccountStatementQuery;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class QuerySideIntegrationTest {
    @Autowired private CommandGateway commandGateway;
    @Autowired private QueryGateway queryGateway;

    @Test
    @Timeout(value = 35, unit = TimeUnit.SECONDS)
    void eventsProjectToAccountAndOperationHistory() throws Exception {
        String id = UUID.randomUUID().toString();
        commandGateway.sendAndWait(new AddAccountCommand(id, "MAD"));
        commandGateway.sendAndWait(new UpdateAccountStatusCommand(id, AccountStatus.ACTIVATED));
        commandGateway.sendAndWait(new CreditAccountCommand(id, new BigDecimal("250.00"), "Deposit"));
        commandGateway.sendAndWait(new DebitAccountCommand(id, new BigDecimal("75.50"), "Payment"));

        AccountStatement statement = null;
        for (int attempt=0; attempt<80; attempt++) {
            try {
                statement = queryGateway.query(new GetAccountStatementQuery(id),
                        ResponseTypes.instanceOf(AccountStatement.class)).get(4, TimeUnit.SECONDS);
                if (statement.operations().size()==2 &&
                        statement.account().balance().compareTo(new BigDecimal("174.50"))==0) break;
            } catch (Exception ignored) {
                // Tracking processor may not have committed the projection yet.
            }
            Thread.sleep(120);
        }
        assertNotNull(statement);
        assertEquals(AccountStatus.ACTIVATED, statement.account().status());
        assertEquals(0, statement.account().balance().compareTo(new BigDecimal("174.50")));
        assertEquals(2, statement.operations().size());
        assertTrue(statement.operations().stream().anyMatch(op -> op.type().name().equals("CREDIT")));
        assertTrue(statement.operations().stream().anyMatch(op -> op.type().name().equals("DEBIT")));
    }
}
