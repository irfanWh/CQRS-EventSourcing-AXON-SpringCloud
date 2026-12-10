package ma.enset.cqrseventsourcingaxonspringcloud.controllers;

import java.util.List;
import java.util.NoSuchElementException;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.*;
import ma.enset.cqrseventsourcingaxonspringcloud.queries.*;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.axonframework.queryhandling.SubscriptionQueryResult;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.Disposable;
import reactor.core.Disposables;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;

@RestController
@RequestMapping("/queries/accounts")
public class AccountQueryController {
    private final QueryGateway gateway;

    public AccountQueryController(QueryGateway gateway) {
        this.gateway = gateway;
    }

    @GetMapping
    public List<AccountView> all() {
        AccountsResponse result = gateway.query(new GetAllAccountsQuery(),
                ResponseTypes.instanceOf(AccountsResponse.class)).join();
        return result.items();
    }

    @GetMapping("/{id}")
    public AccountView byId(@PathVariable String id) {
        return requireAccount(gateway.query(new GetAccountByIdQuery(id),
                ResponseTypes.instanceOf(AccountView.class)).join(), id);
    }

    @GetMapping("/{id}/statement")
    public AccountStatement statement(@PathVariable String id) {
        return requireAccount(gateway.query(new GetAccountStatementQuery(id),
                ResponseTypes.instanceOf(AccountStatement.class)).join(), id);
    }

    @GetMapping(value = "/{id}/watch", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<Flux<ServerSentEvent<Object>>> watch(@PathVariable String id) {
        // An SSE client accepts only text/event-stream: a JSON exception response cannot
        // be negotiated. Return a body-less 404 before opening a stream.
        AccountView account = gateway.query(new GetAccountByIdQuery(id),
                ResponseTypes.instanceOf(AccountView.class)).join();
        if (account == null) return ResponseEntity.notFound().build();

        Flux<ServerSentEvent<Object>> stream = Flux.create(sink -> {
            SubscriptionQueryResult<AccountStatement, AccountOperationView> subscription =
                    gateway.subscriptionQuery(new GetAccountStatementQuery(id),
                            ResponseTypes.instanceOf(AccountStatement.class),
                            ResponseTypes.instanceOf(AccountOperationView.class));
            Disposable.Composite disposables = Disposables.composite();
            sink.onDispose(() -> {
                disposables.dispose();
                subscription.close();
            });

            // Subscribe to the update stream BEFORE telling the browser it is ready.
            // No arbitrary delay: the ready event signals that the listener is installed.
            Disposable initial = subscription.initialResult().subscribe(snapshot -> {
                Disposable updates = subscription.updates().subscribe(operation ->
                                sink.next(ServerSentEvent.builder((Object) operation).event("operation").build()),
                        sink::error);
                disposables.add(updates);
                sink.next(ServerSentEvent.builder((Object) "connected").event("ready").build());
            }, sink::error);
            disposables.add(initial);
        }, FluxSink.OverflowStrategy.LATEST);
        return ResponseEntity.ok().contentType(MediaType.TEXT_EVENT_STREAM).body(stream);
    }

    private static <T> T requireAccount(T value, String id) {
        if (value == null) {
            throw new NoSuchElementException("Account not found: " + id);
        }
        return value;
    }
}
