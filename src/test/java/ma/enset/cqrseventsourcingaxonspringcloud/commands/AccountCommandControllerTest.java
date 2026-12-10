package ma.enset.cqrseventsourcingaxonspringcloud.commands;

import java.math.BigDecimal;
import ma.enset.cqrseventsourcingaxonspringcloud.controllers.AccountCommandController;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AccountCommandControllerTest {
    private final CommandGateway gateway = mock(CommandGateway.class);
    private final AccountCommandController controller = new AccountCommandController(gateway);

    @Test
    void createSendsAddCommandAndReturnsIdentifier() {
        var response = controller.create(new CreateAccountRequest("MAD"));
        assertEquals(201, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().accountId().isBlank());
        verify(gateway).sendAndWait(any(AddAccountCommand.class));
    }

    @Test
    void routesCreditDebitAndStatusChangeThroughCommandGateway() {
        controller.credit("bank-1", new AccountOperationRequest(new BigDecimal("150.00"), "Salaire"));
        controller.debit("bank-1", new AccountOperationRequest(new BigDecimal("50.00"), "Facture"));
        controller.updateStatus("bank-1", new UpdateAccountStatusRequest(AccountStatus.ACTIVATED));
        verify(gateway).sendAndWait(any(CreditAccountCommand.class));
        verify(gateway).sendAndWait(any(DebitAccountCommand.class));
        verify(gateway).sendAndWait(any(UpdateAccountStatusCommand.class));
    }
}
