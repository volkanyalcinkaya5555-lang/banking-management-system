package com.aldervale.banking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.aldervale.banking.dto.CashRequest;
import com.aldervale.banking.dto.TransactionResponse;
import com.aldervale.banking.dto.TransferRequest;
import com.aldervale.banking.entity.Account;
import com.aldervale.banking.entity.AccountType;
import com.aldervale.banking.entity.Category;
import com.aldervale.banking.entity.Role;
import com.aldervale.banking.entity.Transaction;
import com.aldervale.banking.entity.TransactionType;
import com.aldervale.banking.entity.User;
import com.aldervale.banking.exception.BusinessRuleException;
import com.aldervale.banking.exception.InsufficientFundsException;
import com.aldervale.banking.exception.ResourceNotFoundException;
import com.aldervale.banking.repository.AccountRepository;
import com.aldervale.banking.repository.TransactionRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    private static final String ALICE = "alice@example.com";
    private static final String BOB = "bob@example.com";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 5, 20, 14, 30);

    @Mock
    private AccountRepository accounts;
    @Mock
    private TransactionRepository transactions;

    private TransactionService service;
    private Account aliceChecking;
    private Account aliceSavings;
    private Account bobChecking;

    @BeforeEach
    void setUp() {
        service = new TransactionService(accounts, transactions,
                Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        User alice = new User("Alice Stone", ALICE, "hash", Role.CUSTOMER, NOW);
        User bob = new User("Bob Reed", BOB, "hash", Role.CUSTOMER, NOW);
        aliceChecking = account("2000000000", alice, "100.00");
        aliceSavings = account("3000000000", alice, "0.00");
        bobChecking = account("1000000000", bob, "10.00");
        lenient().when(transactions.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void depositIncreasesBalanceAndWritesLedgerEntry() {
        TransactionResponse result = service.deposit(ALICE, "2000000000",
                new CashRequest(new BigDecimal("25.50"), Category.SALARY, "  Bonus  "));

        assertThat(aliceChecking.getBalance()).isEqualByComparingTo("125.50");
        assertThat(result.type()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(result.balanceAfter()).isEqualByComparingTo("125.50");
        assertThat(result.description()).isEqualTo("Bonus");
        assertThat(result.createdAt()).isEqualTo(NOW);
    }

    @Test
    void withdrawalAboveBalanceIsRejectedWithoutLedgerEntry() {
        CashRequest request = new CashRequest(new BigDecimal("100.01"), Category.SHOPPING, null);

        assertThatThrownBy(() -> service.withdraw(ALICE, "2000000000", request))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(aliceChecking.getBalance()).isEqualByComparingTo("100.00");
        verify(transactions, never()).save(any());
    }

    @Test
    void customerCannotTouchSomeoneElsesAccount() {
        CashRequest request = new CashRequest(BigDecimal.ONE, Category.SHOPPING, null);

        assertThatThrownBy(() -> service.withdraw(BOB, "2000000000", request))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.transfer(BOB, transferOf("2000000000", "1000000000", "1.00")))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(aliceChecking.getBalance()).isEqualByComparingTo("100.00");
    }

    @Test
    void incomeCategoryIsNotAcceptedForWithdrawal() {
        CashRequest request = new CashRequest(BigDecimal.ONE, Category.SALARY, null);

        assertThatThrownBy(() -> service.withdraw(ALICE, "2000000000", request))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void transferMovesMoneyAndWritesTwoLinkedEntries() {
        service.transfer(ALICE, transferOf("2000000000", "1000000000", "40.00"));

        assertThat(aliceChecking.getBalance()).isEqualByComparingTo("60.00");
        assertThat(bobChecking.getBalance()).isEqualByComparingTo("50.00");

        List<Transaction> saved = savedTransfer();
        Transaction sent = saved.get(0);
        Transaction received = saved.get(1);
        assertThat(sent.getType()).isEqualTo(TransactionType.TRANSFER_OUT);
        assertThat(sent.getCategory()).isEqualTo(Category.DINING);
        assertThat(sent.getCounterpartyName()).isEqualTo("Bob Reed");
        assertThat(received.getType()).isEqualTo(TransactionType.TRANSFER_IN);
        assertThat(received.getCategory()).isEqualTo(Category.TRANSFER_RECEIVED);
        assertThat(received.getBalanceAfter()).isEqualByComparingTo("50.00");
        assertThat(received.getReference()).isEqualTo(sent.getReference());
    }

    @Test
    void transferBetweenOwnAccountsIsNeitherIncomeNorSpending() {
        service.transfer(ALICE, transferOf("2000000000", "3000000000", "40.00"));

        assertThat(aliceSavings.getBalance()).isEqualByComparingTo("40.00");
        assertThat(savedTransfer()).extracting(Transaction::getCategory)
                .containsOnly(Category.OWN_TRANSFER);
    }

    @Test
    void transferWithInsufficientFundsChangesNothing() {
        assertThatThrownBy(() -> service.transfer(ALICE, transferOf("2000000000", "1000000000", "100.01")))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(aliceChecking.getBalance()).isEqualByComparingTo("100.00");
        assertThat(bobChecking.getBalance()).isEqualByComparingTo("10.00");
        verify(transactions, never()).save(any());
    }

    @Test
    void transferToTheSameAccountIsRejected() {
        assertThatThrownBy(() -> service.transfer(ALICE, transferOf("2000000000", "2000000000", "1.00")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("different accounts");
    }

    @Test
    void transferToUnknownAccountIsRejected() {
        assertThatThrownBy(() -> service.transfer(ALICE, transferOf("2000000000", "9999999999", "1.00")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Recipient");
    }

    @Test
    void locksAccountsInTheSameOrderForBothDirections() {
        service.transfer(ALICE, transferOf("2000000000", "1000000000", "5.00"));
        service.transfer(BOB, transferOf("1000000000", "2000000000", "5.00"));

        InOrder order = inOrder(accounts);
        order.verify(accounts).findForUpdate("1000000000");
        order.verify(accounts).findForUpdate("2000000000");
        order.verify(accounts).findForUpdate("1000000000");
        order.verify(accounts).findForUpdate("2000000000");
    }

    private Account account(String number, User owner, String balance) {
        Account account = new Account(number, owner, AccountType.CHECKING, NOW);
        if (!balance.equals("0.00")) {
            account.deposit(new BigDecimal(balance));
        }
        lenient().when(accounts.findForUpdate(number)).thenReturn(Optional.of(account));
        return account;
    }

    private static TransferRequest transferOf(String from, String to, String amount) {
        return new TransferRequest(from, to, new BigDecimal(amount), Category.DINING, "Lunch");
    }

    private List<Transaction> savedTransfer() {
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactions, times(2)).save(captor.capture());
        return captor.getAllValues();
    }
}
