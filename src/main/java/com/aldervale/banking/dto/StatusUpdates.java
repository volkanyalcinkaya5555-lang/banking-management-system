package com.aldervale.banking.dto;

import com.aldervale.banking.entity.AccountStatus;
import jakarta.validation.constraints.NotNull;

/** Request bodies of the two status switches in the admin panel. */
public final class StatusUpdates {

    private StatusUpdates() {
    }

    public record UserStatus(@NotNull Boolean enabled) {
    }

    public record AccountState(@NotNull AccountStatus status) {
    }
}
