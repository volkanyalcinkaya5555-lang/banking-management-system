package com.aldervale.banking.dto;

import com.aldervale.banking.entity.AccountType;
import jakarta.validation.constraints.NotNull;

public record OpenAccountRequest(@NotNull(message = "Choose an account type") AccountType type) {
}
