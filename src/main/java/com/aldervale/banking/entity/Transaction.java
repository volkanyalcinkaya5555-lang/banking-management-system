package com.aldervale.banking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * One immutable line in an account's ledger. A transfer creates two of them, one per account,
 * that share the same reference.
 */
@Entity
@Table(name = "transactions", indexes = @Index(columnList = "account_id, created_at"))
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 36)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id")
    private Account account;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Category category;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(length = 140)
    private String description;

    @Column(length = 80)
    private String counterpartyName;

    @Column(length = 10)
    private String counterpartyAccountNumber;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Transaction() {
        // required by JPA
    }

    private Transaction(String reference, Account account, TransactionType type, Category category,
                        BigDecimal amount, String description, Account counterparty, LocalDateTime createdAt) {
        this.reference = reference;
        this.account = account;
        this.type = type;
        this.category = category;
        this.amount = amount;
        this.balanceAfter = account.getBalance();
        this.description = description;
        this.createdAt = createdAt;
        if (counterparty != null) {
            this.counterpartyName = counterparty.getOwner().getFullName();
            this.counterpartyAccountNumber = counterparty.getAccountNumber();
        }
    }

    /** Records a cash deposit or withdrawal. Call it after the account balance has been updated. */
    public static Transaction cash(Account account, TransactionType type, Category category,
                                   BigDecimal amount, String description, LocalDateTime createdAt) {
        return new Transaction(newReference(), account, type, category, amount, description, null, createdAt);
    }

    /** Records one side of a transfer. Call it after both balances have been updated. */
    public static Transaction transfer(String reference, Account account, TransactionType type, Category category,
                                       BigDecimal amount, String description, Account counterparty,
                                       LocalDateTime createdAt) {
        return new Transaction(reference, account, type, category, amount, description, counterparty, createdAt);
    }

    public static String newReference() {
        return UUID.randomUUID().toString();
    }

    public Long getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public Account getAccount() {
        return account;
    }

    public TransactionType getType() {
        return type;
    }

    public Category getCategory() {
        return category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public String getDescription() {
        return description;
    }

    public String getCounterpartyName() {
        return counterpartyName;
    }

    public String getCounterpartyAccountNumber() {
        return counterpartyAccountNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
