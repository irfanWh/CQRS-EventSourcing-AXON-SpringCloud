package ma.enset.cqrseventsourcingaxonspringcloud.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
public record CreateAccountRequest(
        @NotBlank @Pattern(regexp = "[A-Z]{3}", message = "Use a 3-letter ISO currency code (e.g., MAD)") String currency) {}
