package ovh.eukon05.lokit.roleservice.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CreateRoleDTOTest {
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
    void acceptsNonBlankRoleFieldsWithinLimits() {
        assertThat(validator.validate(new CreateRoleDTO("Administrator", "Building administration role"))).isEmpty();
    }

    @Test
    void rejectsBlankAndOversizedRoleFields() {
        assertThat(validator.validate(new CreateRoleDTO(" ", "Description"))).isNotEmpty();
        assertThat(validator.validate(new CreateRoleDTO("x".repeat(101), "Description"))).isNotEmpty();
        assertThat(validator.validate(new CreateRoleDTO("Role", "x".repeat(501)))).isNotEmpty();
    }
}
