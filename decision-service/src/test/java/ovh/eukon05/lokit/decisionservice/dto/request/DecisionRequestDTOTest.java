package ovh.eukon05.lokit.decisionservice.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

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
        assertThat(validator.validate(new DecisionRequestDTO("12345678"))).isEmpty();
    }

    @Test
    void rejectsBlankOrWrongLengthCardUid() {
        assertThat(validator.validate(new DecisionRequestDTO("        "))).isNotEmpty();
        assertThat(validator.validate(new DecisionRequestDTO("1234567"))).isNotEmpty();
        assertThat(validator.validate(new DecisionRequestDTO("123456789"))).isNotEmpty();
    }
}
