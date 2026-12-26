package com.aldervale.banking.service;

import com.aldervale.banking.repository.AccountRepository;
import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/** Produces unique, non-sequential 10-digit account numbers. */
@Component
public class AccountNumberGenerator {

    private static final long SMALLEST = 1_000_000_000L;
    private static final long LARGEST_EXCLUSIVE = 10_000_000_000L;

    private final SecureRandom random = new SecureRandom();
    private final AccountRepository accounts;

    public AccountNumberGenerator(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public String next() {
        String candidate;
        do {
            candidate = Long.toString(random.nextLong(SMALLEST, LARGEST_EXCLUSIVE));
        } while (accounts.existsByAccountNumber(candidate));
        return candidate;
    }
}
