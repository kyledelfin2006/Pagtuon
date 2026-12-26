package com.pagtuon.account.controller;

import com.pagtuon.account.dto.ProfileView;
import com.pagtuon.account.security.CurrentUser;
import com.pagtuon.account.service.AccountService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in user's own account. */
@RestController
class ProfileController {

    private final AccountService accounts;

    ProfileController(AccountService accounts) {
        this.accounts = accounts;
    }

    /** {@code GET /api/me}: name, email, role and when the account was created. */
    @GetMapping("/api/me")
    ProfileView mine(@AuthenticationPrincipal CurrentUser user) {
        return accounts.profile(user.id());
    }
}
