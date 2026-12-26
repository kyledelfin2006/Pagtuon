package com.pagtuon.progress.controller;

import com.pagtuon.account.security.CurrentUser;
import com.pagtuon.progress.dto.ProgressView;
import com.pagtuon.progress.service.ProgressService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ProgressController {

    private final ProgressService progress;

    ProgressController(ProgressService progress) {
        this.progress = progress;
    }

    @GetMapping("/api/me/progress")
    ProgressView mine(@AuthenticationPrincipal CurrentUser user) {
        return progress.summary(user.id());
    }
}
