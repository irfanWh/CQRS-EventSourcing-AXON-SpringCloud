package ma.enset.cqrseventsourcingaxonspringcloud.controllers;

import java.util.List;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.*;
import ma.enset.cqrseventsourcingaxonspringcloud.queries.*;
import org.axonframework.queryhandling.QueryGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/queries/accounts")
public class AccountQueryController {
    private final QueryGateway gateway;

    public AccountQueryController(QueryGateway gateway) { this.gateway = gateway; }

    @GetMapping
    public List<AccountView> all() {
        AccountsResponse result = gateway.query(new GetAllAccountsQuery(),
                ResponseTypes.instanceOf(AccountsResponse.class)).join();
        return result.items();
    }

    @GetMapping("/{id}")
    public AccountView byId(@PathVariable String id) {
        return gateway.query(new GetAccountByIdQuery(id),
                ResponseTypes.instanceOf(AccountView.class)).join();
    }

    @GetMapping("/{id}/statement")
    public AccountStatement statement(@PathVariable String id) {
        return gateway.query(new GetAccountStatementQuery(id),
                ResponseTypes.instanceOf(AccountStatement.class)).join();
    }
}
