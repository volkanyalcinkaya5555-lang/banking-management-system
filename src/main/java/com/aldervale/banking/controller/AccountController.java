package com.aldervale.banking.controller;

import com.aldervale.banking.dto.AccountResponse;
import com.aldervale.banking.dto.CashRequest;
import com.aldervale.banking.dto.OpenAccountRequest;
import com.aldervale.banking.dto.RecipientResponse;
import com.aldervale.banking.dto.TransactionResponse;
import com.aldervale.banking.service.AccountService;
import com.aldervale.banking.service.TransactionService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;
    private final TransactionService transactionService;

    public AccountController(AccountService accountService, TransactionService transactionService) {
        this.accountService = accountService;
        this.transactionService = transactionService;
    }

    @GetMapping
    public List<AccountResponse> findOwn(Principal principal) {
        return accountService.findOwn(principal.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse open(Principal principal, @Valid @RequestBody OpenAccountRequest request) {
        return accountService.open(principal.getName(), request.type());
    }

    @GetMapping("/{accountNumber}/recipient")
    public RecipientResponse findRecipient(@PathVariable String accountNumber) {
        return accountService.findRecipient(accountNumber);
    }

    @PostMapping("/{accountNumber}/deposits")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse deposit(Principal principal, @PathVariable String accountNumber,
                                       @Valid @RequestBody CashRequest request) {
        return transactionService.deposit(principal.getName(), accountNumber, request);
    }

    @PostMapping("/{accountNumber}/withdrawals")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse withdraw(Principal principal, @PathVariable String accountNumber,
                                        @Valid @RequestBody CashRequest request) {
        return transactionService.withdraw(principal.getName(), accountNumber, request);
    }
}
