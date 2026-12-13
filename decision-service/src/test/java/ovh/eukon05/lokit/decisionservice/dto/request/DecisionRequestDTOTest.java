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
    void acceptsExactlyEightCharacterCardUid() {
        assertTrue(validator.validate(new DecisionRequestDTO("12345678")).isEmpty());
    }

    @Test
    void rejectsBlankOrWrongLengthCardUid() {
        assertFalse(validator.validate(new DecisionRequestDTO("        ")).isEmpty());
        assertFalse(validator.validate(new DecisionRequestDTO("1234567")).isEmpty());
        assertFalse(validator.validate(new DecisionRequestDTO("123456789")).isEmpty());
    }
}
