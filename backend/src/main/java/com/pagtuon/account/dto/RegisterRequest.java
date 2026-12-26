package com.pagtuon.account.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** There is no role here: everyone registers as a USER. */
public record RegisterRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @Size(min = 8, max = 72, message = "must be 8 to 72 characters long") String password,
        @NotBlank @Size(max = 50)
        @Pattern(regexp = "[^\\p{Cntrl}]*", message = "must not contain control characters") String displayName) {

    /** Records print every field by default. This one must not print the password. */
    @Override
    public String toString() {
        return "RegisterRequest[hidden]";
    }
}
