package com.aldervale.banking.service;

import com.aldervale.banking.dto.CashRequest;
import com.aldervale.banking.dto.PageResponse;
import com.aldervale.banking.dto.TransactionResponse;
import com.aldervale.banking.dto.TransferRequest;
import com.aldervale.banking.entity.Account;
import com.aldervale.banking.entity.Category;
import com.aldervale.banking.entity.Transaction;
import com.aldervale.banking.entity.TransactionType;
import com.aldervale.banking.exception.BusinessRuleException;
import com.aldervale.banking.exception.ResourceNotFoundException;
import com.aldervale.banking.repository.AccountRepository;
import com.aldervale.banking.repository.TransactionRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every method that moves money runs in one database transaction: the balance change and its
 * ledger entry are saved together, or not at all.
 */
@Service
public class TransactionService {

    private static final int MAX_PAGE = 100_000;
    private static final int MAX_PAGE_SIZE = 100;

    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final Clock clock;

    public TransactionService(AccountRepository accounts, TransactionRepository transactions, Clock clock) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Transactional
    public TransactionResponse deposit(String email, String accountNumber, CashRequest request) {
        requireKind(request.category(), Category.Kind.INCOME);
        Account account = lockOwnAccount(email, accountNumber);
        account.deposit(request.amount());
        return record(account, TransactionType.DEPOSIT, request);
    }

    @Transactional
    public TransactionResponse withdraw(String email, String accountNumber, CashRequest request) {
        requireKind(request.category(), Category.Kind.EXPENSE);
        Account account = lockOwnAccount(email, accountNumber);
        account.withdraw(request.amount());
        return record(account, TransactionType.WITHDRAWAL, request);
    }

    /** Moves money between two accounts and returns the sender's ledger entry. */
    @Transactional
    public TransactionResponse transfer(String email, TransferRequest request) {
        String fromNumber = request.fromAccountNumber();
        String toNumber = request.toAccountNumber();
        if (fromNumber.equals(toNumber)) {
            throw new BusinessRuleException("Choose two different accounts");
        }

        // Always lock in the same order. Otherwise two opposite transfers (A to B and B to A)
        // could each hold one lock while waiting for the other one: a deadlock.
        Account from;
        Account to;
        if (fromNumber.compareTo(toNumber) < 0) {
            from = lockOwnAccount(email, fromNumber);
            to = lockRecipient(toNumber);
        } else {
            to = lockRecipient(toNumber);
            from = lockOwnAccount(email, fromNumber);
        }

        boolean betweenOwnAccounts = to.isOwnedBy(email);
        if (!betweenOwnAccounts) {
            requireKind(request.category(), Category.Kind.EXPENSE);
        }
        Category sentAs = betweenOwnAccounts ? Category.OWN_TRANSFER : request.category();
        Category receivedAs = betweenOwnAccounts ? Category.OWN_TRANSFER : Category.TRANSFER_RECEIVED;

        from.withdraw(request.amount());
        to.deposit(request.amount());

        String reference = Transaction.newReference();
        String description = clean(request.description());
        LocalDateTime now = LocalDateTime.now(clock);
        Transaction sent = transactions.save(Transaction.transfer(reference, from, TransactionType.TRANSFER_OUT,
                sentAs, request.amount(), description, to, now));
        transactions.save(Transaction.transfer(reference, to, TransactionType.TRANSFER_IN,
                receivedAs, request.amount(), description, from, now));
        return TransactionResponse.from(sent);
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> findHistory(String email, String accountNumber,
                                                         TransactionType type, int page, int size) {
        PageRequest pageRequest = PageRequest.of(Math.clamp(page, 0, MAX_PAGE), Math.clamp(size, 1, MAX_PAGE_SIZE));
        return PageResponse.from(transactions.findHistory(email, accountNumber, type, pageRequest)
                .map(TransactionResponse::from));
    }

    private TransactionResponse record(Account account, TransactionType type, CashRequest request) {
        Transaction transaction = Transaction.cash(account, type, request.category(), request.amount(),
                clean(request.description()), LocalDateTime.now(clock));
        return TransactionResponse.from(transactions.save(transaction));
    }

    /** Someone else's account gives the same error as a missing one, so numbers cannot be probed here. */
    private Account lockOwnAccount(String email, String accountNumber) {
        return accounts.findForUpdate(accountNumber)
                .filter(account -> account.isOwnedBy(email))
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
    }

    private Account lockRecipient(String accountNumber) {
        return accounts.findForUpdate(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Recipient account not found"));
    }

    private static void requireKind(Category category, Category.Kind kind) {
        if (category.getKind() != kind) {
            throw new BusinessRuleException("Category does not match this type of transaction");
        }
    }

    private static String clean(String description) {
        return description == null || description.isBlank() ? null : description.trim();
    }
}
