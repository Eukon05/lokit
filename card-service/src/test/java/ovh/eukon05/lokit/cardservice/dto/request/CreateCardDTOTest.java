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
    void acceptsEightDigitUid() {
        assertThat(validator.validate(new CreateCardDTO("12345678", UUID.randomUUID(), "Staff card"))).isEmpty();
    }

    @Test
    void acceptsEightCharacterUppercaseHexUid() {
        assertThat(validator.validate(new CreateCardDTO("0ABCDEF9", UUID.randomUUID(), "Staff card"))).isEmpty();
    }

    @Test
    void rejectsNullUid() {
        assertThat(validator.validate(new CreateCardDTO(null, UUID.randomUUID(), "Staff card"))).isNotEmpty();
    }

    @Test
    void rejectsBlankUid() {
        assertThat(validator.validate(new CreateCardDTO(" ", UUID.randomUUID(), "Staff card"))).isNotEmpty();
    }

    @Test
    void rejectsSevenCharacterUid() {
        assertThat(validator.validate(new CreateCardDTO("1234567", UUID.randomUUID(), "Staff card"))).isNotEmpty();
    }

    @Test
    void rejectsNineCharacterUid() {
        assertThat(validator.validate(new CreateCardDTO("123456789", UUID.randomUUID(), "Staff card"))).isNotEmpty();
    }

    @Test
    void rejectsNonHexUid() {
        assertThat(validator.validate(new CreateCardDTO("1234567G", UUID.randomUUID(), "Staff card"))).isNotEmpty();
    }

    @Test
    void rejectsLowercaseHexUid() {
        assertThat(validator.validate(new CreateCardDTO("0abcdef9", UUID.randomUUID(), "Staff card"))).isNotEmpty();
    }

    @Test
    void rejectsMissingUser() {
        assertThat(validator.validate(new CreateCardDTO("12345678", null, "Staff card"))).isNotEmpty();
    }
}
