package ovh.eukon05.lokit.cardservice.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CreateCardDTOTest {
    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void acceptsEightCharacterUidAndRequiredUser() {
        assertThat(validator.validate(new CreateCardDTO("12345678", UUID.randomUUID(), "Staff card"))).isEmpty();
    }

    @Test
    void rejectsBlankOrWrongLengthUidAndMissingUser() {
        assertThat(validator.validate(new CreateCardDTO(" ", UUID.randomUUID(), "Staff card"))).isNotEmpty();
        assertThat(validator.validate(new CreateCardDTO("1234567", UUID.randomUUID(), "Staff card"))).isNotEmpty();
        assertThat(validator.validate(new CreateCardDTO("12345678", null, "Staff card"))).isNotEmpty();
    }
}
