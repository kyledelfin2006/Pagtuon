package com.pagtuon.scenario;

import com.pagtuon.account.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/scenarios/{id}")
class ScenarioController {

    private final ScenarioService scenarios;

    ScenarioController(ScenarioService scenarios) {
        this.scenarios = scenarios;
    }

    @GetMapping
    ScenarioView view(@AuthenticationPrincipal CurrentUser user, @PathVariable String id) {
        return scenarios.view(user.id(), id);
    }

    @PostMapping("/answers")
    AnswerResult answer(
            @AuthenticationPrincipal CurrentUser user,
            @PathVariable String id,
            @Valid @RequestBody AnswerRequest request) {
        return scenarios.answer(user.id(), id, request);
    }

    @PostMapping("/hints")
    HintView hint(
            @AuthenticationPrincipal CurrentUser user,
            @PathVariable String id,
            @Valid @RequestBody HintRequest request) {
        return scenarios.revealHint(user.id(), id, request.stepId());
    }
}
