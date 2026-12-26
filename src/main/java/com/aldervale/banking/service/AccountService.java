package com.aldervale.banking.service;

import com.aldervale.banking.dto.AccountResponse;
import com.aldervale.banking.dto.RecipientResponse;
import com.aldervale.banking.entity.Account;
import com.aldervale.banking.entity.AccountType;
import com.aldervale.banking.entity.User;
import com.aldervale.banking.exception.BusinessRuleException;
import com.aldervale.banking.exception.ResourceNotFoundException;
import com.aldervale.banking.repository.AccountRepository;
import com.aldervale.banking.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    static final int MAX_ACCOUNTS_PER_CUSTOMER = 5;

    private final AccountRepository accounts;
    private final UserRepository users;
    private final AccountNumberGenerator numberGenerator;
    private final Clock clock;

    public AccountService(AccountRepository accounts, UserRepository users,
                          AccountNumberGenerator numberGenerator, Clock clock) {
        this.accounts = accounts;
        this.users = users;
        this.numberGenerator = numberGenerator;
        this.clock = clock;
    }

    @Transactional
    public AccountResponse open(String email, AccountType type) {
        // The lock keeps parallel requests from passing the limit check together.
        User owner = users.findForUpdate(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (accounts.countByOwnerEmail(email) >= MAX_ACCOUNTS_PER_CUSTOMER) {
            throw new BusinessRuleException(
                    "You can have at most " + MAX_ACCOUNTS_PER_CUSTOMER + " accounts");
        }
        Account account = new Account(numberGenerator.next(), owner, type, LocalDateTime.now(clock));
        return AccountResponse.from(accounts.save(account));
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> findOwn(String email) {
        return accounts.findByOwnerEmailOrderByCreatedAtAscIdAsc(email).stream()
                .map(AccountResponse::from)
                .toList();
    }

    /** Lets a sender check who owns an account number before sending money to it. */
    @Transactional(readOnly = true)
    public RecipientResponse findRecipient(String accountNumber) {
        return accounts.findByAccountNumber(accountNumber)
                .map(account -> RecipientResponse.of(accountNumber, account.getOwner().getFullName()))
                .orElseThrow(() -> new ResourceNotFoundException("No account with this number"));
    }
}
