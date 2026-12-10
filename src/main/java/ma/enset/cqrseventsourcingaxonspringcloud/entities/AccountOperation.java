package ma.enset.cqrseventsourcingaxonspringcloud.entities;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.persistence.*;

@Entity
@Table(name = "account_operations", indexes = @Index(name = "idx_account_operation_account", columnList = "account_id"))
public class AccountOperation {
    @Id
    private String id;
    @Column(name = "account_id", nullable = false)
    private String accountId;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OperationType type;
    @Column(nullable = false)
    private String description;
    @Column(nullable = false)
    private Instant occurredAt;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    protected AccountOperation() {}
    public AccountOperation(String id, String accountId, BigDecimal amount,
                             OperationType type, String description, Instant occurredAt, BigDecimal balanceAfter) {
        this.id = id;
        this.accountId = accountId;
        this.amount = amount;
        this.type = type;
        this.description = description;
        this.occurredAt = occurredAt;
        this.balanceAfter = balanceAfter;
    }
    public String getId() { return id; }
    public String getAccountId() { return accountId; }
    public BigDecimal getAmount() { return amount; }
    public OperationType getType() { return type; }
    public String getDescription() { return description; }
    public Instant getOccurredAt() { return occurredAt; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
}
