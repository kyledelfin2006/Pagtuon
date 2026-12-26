package com.pagtuon.progress.controller;

import com.pagtuon.account.security.CurrentUser;
import com.pagtuon.progress.dto.ProgressView;
import com.pagtuon.progress.service.ProgressService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in user's own progress. */
@RestController
class ProgressController {

    private final ProgressService progress;

    ProgressController(ProgressService progress) {
        this.progress = progress;
    }

    /** {@code GET /api/me/progress}: XP, level, completed scenarios and skills. */
    @GetMapping("/api/me/progress")
    ProgressView mine(@AuthenticationPrincipal CurrentUser user) {
        return progress.summary(user.id());
    }
}
