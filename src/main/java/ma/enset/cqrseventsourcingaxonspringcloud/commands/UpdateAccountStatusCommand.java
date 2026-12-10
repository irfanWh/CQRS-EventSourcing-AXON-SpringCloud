package ma.enset.cqrseventsourcingaxonspringcloud.commands;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.AccountStatus;
public record UpdateAccountStatusCommand(@TargetAggregateIdentifier String accountId, AccountStatus status) {}
