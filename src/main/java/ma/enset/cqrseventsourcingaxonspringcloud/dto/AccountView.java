package ma.enset.cqrseventsourcingaxonspringcloud.dto;
import java.math.BigDecimal;
import ma.enset.cqrseventsourcingaxonspringcloud.entities.Account;
public record AccountView(String id, String currency, BigDecimal balance, AccountStatus status) {
    public static AccountView from(Account account) {
        return new AccountView(account.getId(), account.getCurrency(), account.getBalance(), account.getStatus());
    }
}
