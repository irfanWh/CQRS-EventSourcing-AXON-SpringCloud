package ma.enset.cqrseventsourcingaxonspringcloud.entities;

import java.math.BigDecimal;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.AccountStatus;
import jakarta.persistence.*;

@Entity
@Table(name = "bank_accounts")
public class Account {
    @Id
    private String id;
    @Column(nullable = false, length = 3)
    private String currency;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountStatus status;

    protected Account() {}
    public Account(String id, String currency) {
        this.id = id;
        this.currency = currency;
        this.balance = BigDecimal.ZERO.setScale(2);
        this.status = AccountStatus.CREATED;
    }
    public String getId() { return id; }
    public String getCurrency() { return currency; }
    public BigDecimal getBalance() { return balance; }
    public AccountStatus getStatus() { return status; }
    public void setStatus(AccountStatus status) { this.status = status; }
    public void credit(BigDecimal value) { this.balance = balance.add(value); }
    public void debit(BigDecimal value) { this.balance = balance.subtract(value); }
}
