package com.aldervale.banking.controller;

import com.aldervale.banking.dto.PageResponse;
import com.aldervale.banking.dto.TransactionResponse;
import com.aldervale.banking.dto.TransferRequest;
import com.aldervale.banking.entity.TransactionType;
import com.aldervale.banking.service.TransactionService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping("/transactions")
    public PageResponse<TransactionResponse> findHistory(Principal principal,
            @RequestParam(required = false) String accountNumber,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return transactionService.findHistory(principal.getName(), accountNumber, type, page, size);
    }

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse transfer(Principal principal, @Valid @RequestBody TransferRequest request) {
        return transactionService.transfer(principal.getName(), request);
    }
}
