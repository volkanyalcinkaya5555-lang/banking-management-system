package com.aldervale.banking.dto;

import com.aldervale.banking.entity.Account;
import com.aldervale.banking.entity.AccountStatus;
import com.aldervale.banking.entity.AccountType;
import java.math.BigDecimal;

public record AdminAccountResponse(String accountNumber, String ownerName, AccountType type,
                                   AccountStatus status, BigDecimal balance) {

    public static AdminAccountResponse from(Account account) {
        return new AdminAccountResponse(account.getAccountNumber(), account.getOwner().getFullName(),
                account.getType(), account.getStatus(), account.getBalance());
    }
}
