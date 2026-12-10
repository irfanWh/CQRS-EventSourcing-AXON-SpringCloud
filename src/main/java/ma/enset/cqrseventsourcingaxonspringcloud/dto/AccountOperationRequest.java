package ma.enset.cqrseventsourcingaxonspringcloud.dto;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;
public record AccountOperationRequest(
        @NotNull @DecimalMin(value = "0.01") @Digits(integer = 14, fraction = 2) BigDecimal amount,
        @NotBlank @Size(max = 255) String description) {}
