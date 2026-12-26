package com.aldervale.banking.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.aldervale.banking.exception.BusinessRuleException;
import com.aldervale.banking.exception.InsufficientFundsException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AccountTest {

    private Account account;

    @BeforeEach
    void setUp() {
        LocalDateTime now = LocalDateTime.of(2026, 5, 1, 9, 0);
        User owner = new User("Test User", "test@example.com", "hash", Role.CUSTOMER, now);
        account = new Account("1000000001", owner, AccountType.CHECKING, now);
    }

    @Test
    void newAccountStartsEmpty() {
        assertThat(account.getBalance()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void addsDecimalAmountsExactly() {
        // With double arithmetic 0.1 + 0.2 would be 0.30000000000000004.
        account.deposit(new BigDecimal("0.1"));
        account.deposit(new BigDecimal("0.2"));

        assertThat(account.getBalance()).isEqualTo(new BigDecimal("0.30"));
    }

    @Test
    void allowsWithdrawingTheWholeBalance() {
        account.deposit(new BigDecimal("50.00"));
        account.withdraw(new BigDecimal("50.00"));

        assertThat(account.getBalance()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void rejectsWithdrawalAboveBalanceAndKeepsBalance() {
        account.deposit(new BigDecimal("50.00"));

        assertThatThrownBy(() -> account.withdraw(new BigDecimal("50.01")))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(account.getBalance()).isEqualTo(new BigDecimal("50.00"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-5.00", "1.001"})
    void rejectsInvalidAmounts(String amount) {
        assertThatThrownBy(() -> account.deposit(new BigDecimal(amount)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> account.withdraw(new BigDecimal(amount)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void frozenAccountRejectsMovementsUntilUnfrozen() {
        account.deposit(new BigDecimal("50.00"));
        account.freeze();

        assertThatThrownBy(() -> account.deposit(BigDecimal.ONE)).hasMessageContaining("frozen");
        assertThatThrownBy(() -> account.withdraw(BigDecimal.ONE)).hasMessageContaining("frozen");

        account.unfreeze();
        account.withdraw(BigDecimal.ONE);
        assertThat(account.getBalance()).isEqualTo(new BigDecimal("49.00"));
    }
}
