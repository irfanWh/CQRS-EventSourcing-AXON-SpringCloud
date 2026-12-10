package ma.enset.cqrseventsourcingaxonspringcloud.commands;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.AccountStatus;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BankAccountCommandIntegrationTest {
    @Autowired private CommandGateway commands;
    @Autowired private EventStore eventStore;

    @Test
    void commandHandlersPersistEventsAndReplayAggregateState() {
        String id = UUID.randomUUID().toString();
        commands.sendAndWait(new AddAccountCommand(id, "MAD"));
        commands.sendAndWait(new UpdateAccountStatusCommand(id, AccountStatus.ACTIVATED));
        commands.sendAndWait(new CreditAccountCommand(id, new BigDecimal("200.00"), "Deposit"));
        commands.sendAndWait(new DebitAccountCommand(id, new BigDecimal("75.50"), "Purchase"));
        List<?> events = eventStore.readEvents(id).asStream().map(e -> e.getPayload()).toList();
        assertEquals(4, events.size());
        assertEquals("AccountCreatedEvent", events.get(0).getClass().getSimpleName());
        assertEquals("AccountDebitedEvent", events.get(3).getClass().getSimpleName());

        assertThrows(Exception.class, () ->
                commands.sendAndWait(new DebitAccountCommand(id, new BigDecimal("9999.00"), "Overdraft")));
        assertEquals(4, eventStore.readEvents(id).asStream().count());
    }
}
