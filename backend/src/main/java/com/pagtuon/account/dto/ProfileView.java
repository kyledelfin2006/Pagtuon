package com.pagtuon.account.dto;

import com.pagtuon.account.domain.Role;
import java.time.Instant;

/** What a user sees about their own account. */
public record ProfileView(String displayName, String email, Role role, Instant createdAt) {
}
