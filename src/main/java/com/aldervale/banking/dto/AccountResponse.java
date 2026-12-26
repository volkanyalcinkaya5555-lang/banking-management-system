package com.aldervale.banking.dto;

import com.aldervale.banking.entity.Account;
import com.aldervale.banking.entity.AccountStatus;
import com.aldervale.banking.entity.AccountType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountResponse(String accountNumber, AccountType type, AccountStatus status,
                              BigDecimal balance, LocalDateTime createdAt) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(account.getAccountNumber(), account.getType(), account.getStatus(),
                account.getBalance(), account.getCreatedAt());
    }
}
