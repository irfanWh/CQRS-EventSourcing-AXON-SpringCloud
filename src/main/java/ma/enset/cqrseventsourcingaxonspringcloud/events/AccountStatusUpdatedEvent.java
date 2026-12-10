package ma.enset.cqrseventsourcingaxonspringcloud.events;
import ma.enset.cqrseventsourcingaxonspringcloud.dto.AccountStatus;
public record AccountStatusUpdatedEvent(String accountId, AccountStatus status) {}
