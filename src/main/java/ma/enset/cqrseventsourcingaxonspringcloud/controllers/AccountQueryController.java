package ma.enset.cqrseventsourcingaxonspringcloud.controllers;

import java.util.List;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.*;
import ma.enset.cqrseventsourcingaxonspringcloud.queries.*;
import org.axonframework.queryhandling.QueryGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;
import org.axonframework.queryhandling.SubscriptionQueryResult;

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

    @GetMapping(value = "/{id}/watch", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Object>> watch(@PathVariable String id) {
        SubscriptionQueryResult<AccountStatement, AccountOperationView> subscription =
                gateway.subscriptionQuery(new GetAccountStatementQuery(id),
                        ResponseTypes.instanceOf(AccountStatement.class),
                        ResponseTypes.instanceOf(AccountOperationView.class));
        Flux<ServerSentEvent<Object>> ready = Flux.just(
                ServerSentEvent.builder((Object) "connected").event("ready").build())
                .delayElements(java.time.Duration.ofMillis(1500));
        Flux<ServerSentEvent<Object>> updates = subscription.updates()
                .map(operation -> ServerSentEvent.builder((Object) operation)
                        .event("operation").build());
        return subscription.initialResult().thenMany(Flux.merge(updates, ready))
                .doFinally(signal -> subscription.close());
    }

    @GetMapping("/{id}/statement")
    public AccountStatement statement(@PathVariable String id) {
        return gateway.query(new GetAccountStatementQuery(id),
                ResponseTypes.instanceOf(AccountStatement.class)).join();
    }
}
