package com.pagtuon.account.dto;

import com.pagtuon.account.domain.Role;

public record UserView(long id, String email, String displayName, Role role) {
}
