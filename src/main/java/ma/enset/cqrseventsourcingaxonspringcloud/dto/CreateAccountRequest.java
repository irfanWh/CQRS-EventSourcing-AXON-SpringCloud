package ma.enset.cqrseventsourcingaxonspringcloud.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import ma.enset.cqrseventsourcingaxonspringcloud.validation.IsoCurrency;

public record CreateAccountRequest(
        @NotBlank
        @Pattern(regexp = "[A-Z]{3}", message = "Currency must use three uppercase letters")
        @IsoCurrency String currency) {}
