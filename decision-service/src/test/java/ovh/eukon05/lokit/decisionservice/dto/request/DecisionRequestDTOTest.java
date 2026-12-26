package ovh.eukon05.lokit.decisionservice.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DecisionRequestDTOTest {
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
    void acceptsEightDigitCardUid() {
        assertTrue(validator.validate(new DecisionRequestDTO("12345678")).isEmpty());
    }

    @Test
    void acceptsEightCharacterUppercaseHexCardUid() {
        assertTrue(validator.validate(new DecisionRequestDTO("0ABCDEF9")).isEmpty());
    }

    @Test
    void rejectsNullCardUid() {
        assertFalse(validator.validate(new DecisionRequestDTO(null)).isEmpty());
    }

    @Test
    void rejectsBlankCardUid() {
        assertFalse(validator.validate(new DecisionRequestDTO("        ")).isEmpty());
    }

    @Test
    void rejectsSevenCharacterCardUid() {
        assertFalse(validator.validate(new DecisionRequestDTO("1234567")).isEmpty());
    }

    @Test
    void rejectsNineCharacterCardUid() {
        assertFalse(validator.validate(new DecisionRequestDTO("123456789")).isEmpty());
    }

    @Test
    void rejectsNonHexCardUid() {
        assertFalse(validator.validate(new DecisionRequestDTO("1234567G")).isEmpty());
    }

    @Test
    void rejectsLowercaseHexCardUid() {
        assertFalse(validator.validate(new DecisionRequestDTO("0abcdef9")).isEmpty());
    }
}
