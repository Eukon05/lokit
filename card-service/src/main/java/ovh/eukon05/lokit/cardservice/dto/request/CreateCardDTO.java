package ovh.eukon05.lokit.cardservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ovh.eukon05.lokit.cardservice.validation.CardId;

import java.util.UUID;

public record CreateCardDTO(@CardId String id, @NotNull UUID userId,
                            @NotBlank @Size(max = 100) String name) {
}
