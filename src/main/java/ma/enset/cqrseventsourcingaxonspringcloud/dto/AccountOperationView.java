package ma.enset.cqrseventsourcingaxonspringcloud.dto;
import java.math.BigDecimal;
import java.time.Instant;
import ma.enset.cqrseventsourcingaxonspringcloud.entities.*;
public record AccountOperationView(String id, String accountId, BigDecimal amount,
                                  OperationType type, String description, Instant occurredAt,
                                  BigDecimal balanceAfter) {
    public static AccountOperationView from(AccountOperation op) {
        return new AccountOperationView(op.getId(), op.getAccountId(), op.getAmount(), op.getType(),
                op.getDescription(), op.getOccurredAt(), op.getBalanceAfter());
    }
}
