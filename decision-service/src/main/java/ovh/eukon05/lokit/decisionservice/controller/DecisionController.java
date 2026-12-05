package ovh.eukon05.lokit.decisionservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ovh.eukon05.lokit.decisionservice.dto.request.DecisionRequestDTO;
import ovh.eukon05.lokit.decisionservice.dto.response.GetDecisionDTO;
import ovh.eukon05.lokit.decisionservice.facade.DecisionFacade;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/decision")
@RequiredArgsConstructor
public class DecisionController {
    private final DecisionFacade decisionFacade;

    @PostMapping
    public GetDecisionDTO getDecision(@AuthenticationPrincipal UUID deviceId, @RequestBody @Valid DecisionRequestDTO requestDTO) {
        return decisionFacade.getDecision(requestDTO.cardId(), deviceId);
    }

}
