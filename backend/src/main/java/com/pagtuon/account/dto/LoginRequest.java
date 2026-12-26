package com.pagtuon.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 254) String email, @NotNull @Size(max = 1000) String password) {

    @Override
    public String toString() {
        return "LoginRequest[hidden]";
    }
}
