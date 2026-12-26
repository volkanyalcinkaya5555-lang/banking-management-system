package com.aldervale.banking.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotNull(message = "Enter your full name")
        @Pattern(regexp = ".*\\p{L}.*", message = "Enter your full name")
        @Size(max = 80, message = "Name can have at most 80 characters")
        String fullName,

        @NotBlank(message = "Enter your email address")
        @Email(message = "Enter a valid email address")
        @Size(max = 120, message = "Email can have at most 120 characters")
        String email,

        // Printable ASCII only, because BCrypt accepts at most 72 bytes.
        @NotNull(message = "Choose a password")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)[\\x20-\\x7E]{8,72}$",
                message = "Use 8-72 characters with at least one letter and one number")
        String password) {
}
