package com.aldervale.banking.dto;

import com.aldervale.banking.entity.Transaction;
import com.aldervale.banking.entity.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminTransactionResponse(Long id, String customerName, String accountNumber, TransactionType type,
                                       BigDecimal amount, LocalDateTime createdAt) {

    public static AdminTransactionResponse from(Transaction transaction) {
        return new AdminTransactionResponse(transaction.getId(),
                transaction.getAccount().getOwner().getFullName(), transaction.getAccount().getAccountNumber(),
                transaction.getType(), transaction.getAmount(), transaction.getCreatedAt());
    }
}
