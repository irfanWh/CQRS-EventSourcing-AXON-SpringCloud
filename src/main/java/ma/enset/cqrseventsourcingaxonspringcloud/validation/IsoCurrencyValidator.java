package ma.enset.cqrseventsourcingaxonspringcloud.validation;

import java.util.Currency;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public final class IsoCurrencyValidator implements ConstraintValidator<IsoCurrency, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true; // The separate @NotBlank constraint handles emptiness.
        }
        try {
            Currency.getInstance(value);
            return true;
        } catch (IllegalArgumentException invalidCurrency) {
            return false;
        }
    }
}
