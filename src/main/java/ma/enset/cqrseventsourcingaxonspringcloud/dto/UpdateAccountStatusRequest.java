package ma.enset.cqrseventsourcingaxonspringcloud.dto;
import jakarta.validation.constraints.NotNull;
public record UpdateAccountStatusRequest(@NotNull AccountStatus status) {}
