package com.pagtuon.account;

public record UserView(long id, String email, String displayName, Role role) {
}
