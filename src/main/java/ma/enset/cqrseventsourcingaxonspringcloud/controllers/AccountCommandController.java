package ma.enset.cqrseventsourcingaxonspringcloud.controllers;

import java.util.UUID;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import ma.enset.cqrseventsourcingaxonspringcloud.commands.*;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.*;

@RestController
@RequestMapping("/commands/accounts")
public class AccountCommandController {
    private final CommandGateway gateway;

    public AccountCommandController(CommandGateway gateway) { this.gateway = gateway; }

    @PostMapping
    public ResponseEntity<CommandReceipt> create(@Valid @RequestBody CreateAccountRequest request) {
        String id = UUID.randomUUID().toString();
        gateway.sendAndWait(new AddAccountCommand(id, request.currency()));
        return ResponseEntity.status(HttpStatus.CREATED).body(new CommandReceipt(id, "CREATED"));
    }

    @PostMapping("/{id}/credit")
    public CommandReceipt credit(@PathVariable String id, @Valid @RequestBody AccountOperationRequest request) {
        gateway.sendAndWait(new CreditAccountCommand(id, request.amount(), request.description()));
        return new CommandReceipt(id, "CREDITED");
    }

    @PostMapping("/{id}/debit")
    public CommandReceipt debit(@PathVariable String id, @Valid @RequestBody AccountOperationRequest request) {
        gateway.sendAndWait(new DebitAccountCommand(id, request.amount(), request.description()));
        return new CommandReceipt(id, "DEBITED");
    }

    @PatchMapping("/{id}/status")
    public CommandReceipt updateStatus(@PathVariable String id, @Valid @RequestBody UpdateAccountStatusRequest request) {
        gateway.sendAndWait(new UpdateAccountStatusCommand(id, request.status()));
        return new CommandReceipt(id, request.status().name());
    }
}
