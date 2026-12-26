package com.aldervale.banking.service;

import com.aldervale.banking.dto.AdminAccountResponse;
import com.aldervale.banking.dto.AdminOverviewResponse;
import com.aldervale.banking.dto.AdminTransactionResponse;
import com.aldervale.banking.dto.AdminUserResponse;
import com.aldervale.banking.entity.Account;
import com.aldervale.banking.entity.AccountStatus;
import com.aldervale.banking.entity.Role;
import com.aldervale.banking.entity.User;
import com.aldervale.banking.exception.BusinessRuleException;
import com.aldervale.banking.exception.ResourceNotFoundException;
import com.aldervale.banking.repository.AccountRepository;
import com.aldervale.banking.repository.TransactionRepository;
import com.aldervale.banking.repository.UserRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdminService {

    private static final int LATEST_TRANSACTIONS = 15;

    private final UserRepository users;
    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final SessionRegistry sessions;

    public AdminService(UserRepository users, AccountRepository accounts, TransactionRepository transactions,
                        SessionRegistry sessions) {
        this.users = users;
        this.accounts = accounts;
        this.transactions = transactions;
        this.sessions = sessions;
    }

    public AdminOverviewResponse overview() {
        return new AdminOverviewResponse(users.countByRole(Role.CUSTOMER), accounts.count(),
                transactions.count(), accounts.sumBalances());
    }

    public List<AdminUserResponse> findUsers() {
        return users.findAllByOrderByCreatedAtDesc().stream().map(AdminUserResponse::from).toList();
    }

    public List<AdminAccountResponse> findAccounts() {
        return accounts.findAllByOrderByCreatedAtDescIdDesc().stream().map(AdminAccountResponse::from).toList();
    }

    public List<AdminTransactionResponse> findLatestTransactions() {
        return transactions.findLatest(PageRequest.of(0, LATEST_TRANSACTIONS)).stream()
                .map(AdminTransactionResponse::from)
                .toList();
    }

    @Transactional
    public AdminUserResponse setUserEnabled(Long userId, boolean enabled) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() == Role.ADMIN) {
            throw new BusinessRuleException("Administrators cannot be disabled");
        }
        user.setEnabled(enabled);
        if (!enabled) {
            endSessions(user.getEmail());
        }
        return AdminUserResponse.from(user);
    }

    @Transactional
    public AdminAccountResponse setAccountStatus(String accountNumber, AccountStatus status) {
        Account account = accounts.findForUpdate(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        if (status == AccountStatus.FROZEN) {
            account.freeze();
        } else {
            account.unfreeze();
        }
        return AdminAccountResponse.from(account);
    }

    /** Signs a disabled user out everywhere instead of waiting for the session to time out. */
    private void endSessions(String email) {
        sessions.getAllPrincipals().stream()
                .filter(principal -> principal instanceof UserDetails details && details.getUsername().equals(email))
                .flatMap(principal -> sessions.getAllSessions(principal, false).stream())
                .forEach(SessionInformation::expireNow);
    }
}
