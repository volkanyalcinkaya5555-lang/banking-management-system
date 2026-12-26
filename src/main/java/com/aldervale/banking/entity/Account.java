package com.aldervale.banking.entity;

import com.aldervale.banking.exception.BusinessRuleException;
import com.aldervale.banking.exception.InsufficientFundsException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * A customer's account. The balance has no setter: it only changes through
 * {@link #deposit} and {@link #withdraw}, so the account can never break its own rules.
 */
@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String accountNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id")
    private User owner;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus status = AccountStatus.ACTIVE;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO.setScale(2);

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Version
    private long version;

    protected Account() {
        // required by JPA
    }

    public Account(String accountNumber, User owner, AccountType type, LocalDateTime createdAt) {
        this.accountNumber = accountNumber;
        this.owner = owner;
        this.type = type;
        this.createdAt = createdAt;
    }

    public void deposit(BigDecimal amount) {
        BigDecimal value = requireValidAmount(amount);
        requireActive();
        balance = balance.add(value);
    }

    public void withdraw(BigDecimal amount) {
        BigDecimal value = requireValidAmount(amount);
        requireActive();
        if (balance.compareTo(value) < 0) {
            throw new InsufficientFundsException();
        }
        balance = balance.subtract(value);
    }

    public void freeze() {
        status = AccountStatus.FROZEN;
    }

    public void unfreeze() {
        status = AccountStatus.ACTIVE;
    }

    public boolean isOwnedBy(String email) {
        return owner.getEmail().equals(email);
    }

    private void requireActive() {
        if (status != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("Account ending in " + lastFourDigits() + " is frozen");
        }
    }

    private static BigDecimal requireValidAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new BusinessRuleException("Amount must be greater than zero");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new BusinessRuleException("Amount can have at most two decimal places");
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    private String lastFourDigits() {
        return accountNumber.substring(accountNumber.length() - 4);
    }

    public Long getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public User getOwner() {
        return owner;
    }

    public AccountType getType() {
        return type;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
