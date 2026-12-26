package com.aldervale.banking.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.aldervale.banking.dto.CashRequest;
import com.aldervale.banking.dto.TransferRequest;
import com.aldervale.banking.entity.AccountType;
import com.aldervale.banking.entity.Category;
import com.aldervale.banking.entity.Role;
import com.aldervale.banking.entity.User;
import com.aldervale.banking.exception.BusinessRuleException;
import com.aldervale.banking.exception.InsufficientFundsException;
import com.aldervale.banking.repository.AccountRepository;
import com.aldervale.banking.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Runs real parallel database transactions to prove that no money is lost or created. */
@SpringBootTest(properties = {
        "app.demo-data.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:concurrency;DB_CLOSE_DELAY=-1"})
class TransferConcurrencyTest {

    @Autowired
    private TransactionService transactionService;
    @Autowired
    private AccountService accountService;
    @Autowired
    private AccountRepository accounts;
    @Autowired
    private UserRepository users;

    private String email;
    private String first;
    private String second;

    @BeforeEach
    void setUp() {
        // These tests commit their data, so each one works with its own customer.
        email = UUID.randomUUID() + "@example.com";
        users.save(new User("Parallel User", email, "hash", Role.CUSTOMER, LocalDateTime.now()));
        first = accountService.open(email, AccountType.CHECKING).accountNumber();
        second = accountService.open(email, AccountType.SAVINGS).accountNumber();
    }

    @Test
    void oppositeTransfersNeitherDeadlockNorLoseMoney() throws Exception {
        fund(first, "500.00");
        fund(second, "500.00");
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            tasks.add(transfer(first, second, "3.00"));
            tasks.add(transfer(second, first, "2.00"));
        }

        assertThat(runInParallel(tasks)).containsOnly(true);

        assertThat(balanceOf(first)).isEqualByComparingTo("460.00");
        assertThat(balanceOf(second)).isEqualByComparingTo("540.00");
    }

    @Test
    void parallelTransfersCannotOverdrawAnAccount() throws Exception {
        fund(first, "100.00");
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            tasks.add(transfer(first, second, "10.00"));
        }

        assertThat(runInParallel(tasks)).filteredOn(succeeded -> succeeded).hasSize(10);

        assertThat(balanceOf(first)).isEqualByComparingTo("0.00");
        assertThat(balanceOf(second)).isEqualByComparingTo("100.00");
    }

    @Test
    void parallelRequestsCannotExceedTheAccountLimit() throws Exception {
        List<Callable<Boolean>> tasks = Collections.nCopies(12, () -> {
            try {
                accountService.open(email, AccountType.SAVINGS);
                return true;
            } catch (BusinessRuleException ex) {
                return false;
            }
        });

        runInParallel(tasks);

        assertThat(accountService.findOwn(email)).hasSize(AccountService.MAX_ACCOUNTS_PER_CUSTOMER);
    }

    /** Returns false when the transfer was refused for insufficient funds; other errors fail the test. */
    private Callable<Boolean> transfer(String from, String to, String amount) {
        return () -> {
            try {
                transactionService.transfer(email,
                        new TransferRequest(from, to, new BigDecimal(amount), Category.OWN_TRANSFER, null));
                return true;
            } catch (InsufficientFundsException ex) {
                return false;
            }
        };
    }

    private static List<Boolean> runInParallel(List<Callable<Boolean>> tasks) throws Exception {
        List<Boolean> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            for (Future<Boolean> future : executor.invokeAll(tasks, 30, TimeUnit.SECONDS)) {
                results.add(future.get());
            }
        }
        return results;
    }

    private void fund(String accountNumber, String amount) {
        transactionService.deposit(email, accountNumber,
                new CashRequest(new BigDecimal(amount), Category.OTHER_INCOME, null));
    }

    private BigDecimal balanceOf(String accountNumber) {
        return accounts.findByAccountNumber(accountNumber).orElseThrow().getBalance();
    }
}
