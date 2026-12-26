package ovh.eukon05.lokit.cardservice.dto.request;

import jakarta.validation.constraints.NotEmpty;
import ovh.eukon05.lokit.cardservice.validation.CardId;

import java.util.Set;

public record FindCardsByIdDTO(@NotEmpty Set<@CardId String> cardIds) {
}
