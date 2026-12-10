package ma.enset.cqrseventsourcingaxonspringcloud.events;
import java.math.BigDecimal;
import java.time.Instant;
public record AccountDebitedEvent(String accountId, String operationId, BigDecimal amount, String description, Instant occurredAt) {}
