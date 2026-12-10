package ma.enset.cqrseventsourcingaxonspringcloud.events;
import java.math.BigDecimal;
import java.time.Instant;
public record AccountCreditedEvent(String accountId, String operationId, BigDecimal amount, String description, Instant occurredAt) {}
