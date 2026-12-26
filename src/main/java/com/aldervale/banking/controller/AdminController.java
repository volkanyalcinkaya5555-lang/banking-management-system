package com.aldervale.banking.controller;

import com.aldervale.banking.dto.AdminAccountResponse;
import com.aldervale.banking.dto.AdminOverviewResponse;
import com.aldervale.banking.dto.AdminTransactionResponse;
import com.aldervale.banking.dto.AdminUserResponse;
import com.aldervale.banking.dto.StatusUpdates;
import com.aldervale.banking.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Only reachable with the ADMIN role, see SecurityConfig. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/overview")
    public AdminOverviewResponse overview() {
        return adminService.overview();
    }

    @GetMapping("/users")
    public List<AdminUserResponse> findUsers() {
        return adminService.findUsers();
    }

    @PatchMapping("/users/{userId}")
    public AdminUserResponse updateUser(@PathVariable Long userId,
                                        @Valid @RequestBody StatusUpdates.UserStatus request) {
        return adminService.setUserEnabled(userId, request.enabled());
    }

    @GetMapping("/accounts")
    public List<AdminAccountResponse> findAccounts() {
        return adminService.findAccounts();
    }

    @PatchMapping("/accounts/{accountNumber}")
    public AdminAccountResponse updateAccount(@PathVariable String accountNumber,
                                              @Valid @RequestBody StatusUpdates.AccountState request) {
        return adminService.setAccountStatus(accountNumber, request.status());
    }

    @GetMapping("/transactions")
    public List<AdminTransactionResponse> findLatestTransactions() {
        return adminService.findLatestTransactions();
    }
}
