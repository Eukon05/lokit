package ovh.eukon05.lokit.decisionservice.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class CardIdValidator implements ConstraintValidator<CardId, String> {
    private static final Pattern pattern = Pattern.compile("^([A-F0-9]{8})$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value != null && pattern.matcher(value).matches();
    }
}
