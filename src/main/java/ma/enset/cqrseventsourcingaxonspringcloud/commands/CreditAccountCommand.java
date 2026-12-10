package ma.enset.cqrseventsourcingaxonspringcloud.commands;
import java.math.BigDecimal;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
public record CreditAccountCommand(@TargetAggregateIdentifier String accountId, BigDecimal amount, String description) {}
