package ovh.eukon05.lokit.decisionservice.dto.request;

import ovh.eukon05.lokit.decisionservice.validation.CardId;

public record DecisionRequestDTO(@CardId String cardId) {
}
