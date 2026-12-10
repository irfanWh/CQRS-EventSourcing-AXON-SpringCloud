package ma.enset.cqrseventsourcingaxonspringcloud.queries;

import java.util.NoSuchElementException;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.*;
import ma.enset.cqrseventsourcingaxonspringcloud.repositories.*;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AccountQueryHandler {
    private final AccountRepository accounts;
    private final AccountOperationRepository operations;

    public AccountQueryHandler(AccountRepository accounts, AccountOperationRepository operations) {
        this.accounts = accounts;
        this.operations = operations;
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public AccountsResponse handle(GetAllAccountsQuery query) {
        return new AccountsResponse(accounts.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream().map(AccountView::from).toList());
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public AccountView handle(GetAccountByIdQuery query) {
        return AccountView.from(accounts.findById(query.accountId()).orElseThrow(
                () -> new NoSuchElementException("Account not found: " + query.accountId())));
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public AccountStatement handle(GetAccountStatementQuery query) {
        AccountView account = handle(new GetAccountByIdQuery(query.accountId()));
        return new AccountStatement(account,
                operations.findByAccountIdOrderByOccurredAtDesc(query.accountId())
                        .stream().map(AccountOperationView::from).toList());
    }
}
