package ovh.eukon05.lokit.decisionservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DecisionRequestDTO(@NotBlank @Size(min = 8, max = 8) String cardId) {
}
