package ma.enset.cqrseventsourcingaxonspringcloud.commands;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
public record AddAccountCommand(@TargetAggregateIdentifier String accountId, String currency) {}
