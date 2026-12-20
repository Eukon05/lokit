package ovh.eukon05.lokit.deviceservice.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CreateDeviceDTOTest {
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
    void acceptsAndNormalizesMacAddress() {
        CreateDeviceDTO dto = new CreateDeviceDTO("Front reader", "Main entrance reader", "aa:bb:cc:dd:ee:ff");

        assertThat(dto.physicalAddress()).isEqualTo("AA:BB:CC:DD:EE:FF");
        assertThat(validator.validate(dto)).isEmpty();
    }

    @Test
    void rejectsIncompleteOrMalformedMacAddressAndBlankName() {
        assertThat(validator.validate(new CreateDeviceDTO("Reader", "Description", "AA:BB:CC:DD:EE:F"))).isNotEmpty();
        assertThat(validator.validate(new CreateDeviceDTO("Reader", "Description", "not-a-mac-address"))).isNotEmpty();
        assertThat(validator.validate(new CreateDeviceDTO(" ", "Description", "AA:BB:CC:DD:EE:FF"))).isNotEmpty();
    }
}
