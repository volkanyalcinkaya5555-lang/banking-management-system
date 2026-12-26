package com.aldervale.banking.dto;

import com.aldervale.banking.entity.Category;
import com.aldervale.banking.entity.Transaction;
import com.aldervale.banking.entity.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(Long id, String reference, String accountNumber, TransactionType type,
                                  Category category, BigDecimal amount, BigDecimal balanceAfter,
                                  String description, String counterpartyName,
                                  String counterpartyAccountNumber, LocalDateTime createdAt) {

    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(transaction.getId(), transaction.getReference(),
                transaction.getAccount().getAccountNumber(), transaction.getType(), transaction.getCategory(),
                transaction.getAmount(), transaction.getBalanceAfter(), transaction.getDescription(),
                transaction.getCounterpartyName(), transaction.getCounterpartyAccountNumber(),
                transaction.getCreatedAt());
    }
}
