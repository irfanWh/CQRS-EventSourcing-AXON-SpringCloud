package ma.enset.cqrseventsourcingaxonspringcloud.commands;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import ma.enset.cqrseventsourcingaxonspringcloud.dto.AccountStatement;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.AccountStatus;
import ma.enset.cqrseventsourcingaxonspringcloud.queries.GetAccountStatementQuery;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Optional integration test requiring Docker Axon Server and PostgreSQL:
 *   source .env (export variables)
 *   DB_NAME=bankdb_axon mvn -Dtest=AxonServerIntegrationTest
 *      -DrunAxonServerIntegration=true test
 *
 * This test stays skipped for ordinary H2-only "mvn test" runs.
 */
@SpringBootTest
@ActiveProfiles({"postgres", "axonserver"})
@EnabledIfSystemProperty(named = "runAxonServerIntegration", matches = "true")
class AxonServerIntegrationTest {

    @Autowired CommandGateway commandGateway;
    @Autowired QueryGateway queryGateway;
    @Autowired EventStore eventStore;

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void eventsAreStoredOnAxonServerAndProjectedIntoPostgres() throws Exception {
        String id = UUID.randomUUID().toString();

        commandGateway.sendAndWait(new AddAccountCommand(id, "MAD"));
        commandGateway.sendAndWait(new UpdateAccountStatusCommand(id, AccountStatus.ACTIVATED));
        commandGateway.sendAndWait(new CreditAccountCommand(id, new BigDecimal("300.00"), "Axon Server test credit"));
        commandGateway.sendAndWait(new DebitAccountCommand(id, new BigDecimal("125.25"), "Axon Server test debit"));

        // This is the AxonServerEventStore when the 'axonserver' profile is enabled.
        assertEquals(4, eventStore.readEvents(id).asStream().count());
        assertTrue(eventStore.getClass().getSimpleName().toLowerCase().contains("axonserver"),
                "The Event Store must be provided by Axon Server, not the JPA Event Store");

        AccountStatement statement = null;
        for (int attempt = 0; attempt < 100; attempt++) {
            try {
                statement = queryGateway.query(new GetAccountStatementQuery(id),
                        ResponseTypes.instanceOf(AccountStatement.class)).get(4, TimeUnit.SECONDS);
                if (statement.operations().size() == 2 &&
                        statement.account().balance().compareTo(new BigDecimal("174.75")) == 0) {
                    break;
                }
            } catch (Exception ignored) {
                // CQRS projections are eventually consistent.
            }
            Thread.sleep(120);
        }

        assertNotNull(statement);
        assertEquals(AccountStatus.ACTIVATED, statement.account().status());
        assertEquals(0, statement.account().balance().compareTo(new BigDecimal("174.75")));
        assertEquals(2, statement.operations().size());
        assertThrows(Exception.class, () -> commandGateway.sendAndWait(
                new DebitAccountCommand(id, new BigDecimal("9999.99"), "Overdraft rejected")));
        assertEquals(4, eventStore.readEvents(id).asStream().count());
    }
}
