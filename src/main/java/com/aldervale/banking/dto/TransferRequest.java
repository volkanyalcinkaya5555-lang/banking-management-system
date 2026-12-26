package com.aldervale.banking.dto;

import com.aldervale.banking.entity.Category;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record TransferRequest(
        @NotBlank(message = "Choose the account to send from")
        String fromAccountNumber,

        @NotNull(message = "Enter the recipient's account number")
        @Pattern(regexp = "\\d{10}", message = "Account numbers have exactly 10 digits")
        String toAccountNumber,

        @NotNull(message = "Enter an amount")
        @DecimalMin(value = "0.01", message = "Amount must be at least $0.01")
        @Digits(integer = 6, fraction = 2, message = "Use at most two decimals and stay below $1,000,000")
        BigDecimal amount,

        @NotNull(message = "Choose a category")
        Category category,

        @Size(max = 140, message = "Description can have at most 140 characters")
        String description) {
}
