package ovh.eukon05.lokit.roomservice.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CreateRoomDTOTest {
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
    void acceptsNonBlankRoomFieldsWithinLimits() {
        assertThat(validator.validate(new CreateRoomDTO("Server room", "Restricted infrastructure area"))).isEmpty();
    }

    @Test
    void rejectsBlankAndOversizedRoomFields() {
        assertThat(validator.validate(new CreateRoomDTO(" ", "Description"))).isNotEmpty();
        assertThat(validator.validate(new CreateRoomDTO("x".repeat(101), "Description"))).isNotEmpty();
        assertThat(validator.validate(new CreateRoomDTO("Room", "x".repeat(501)))).isNotEmpty();
    }
}
