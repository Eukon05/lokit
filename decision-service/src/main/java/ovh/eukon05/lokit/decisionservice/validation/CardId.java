package ovh.eukon05.lokit.decisionservice.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = CardIdValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface CardId {
    String message() default "Invalid card id";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
