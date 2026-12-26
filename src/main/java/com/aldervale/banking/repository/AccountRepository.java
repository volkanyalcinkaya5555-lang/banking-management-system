package com.aldervale.banking.repository;

import com.aldervale.banking.entity.Account;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AccountRepository extends JpaRepository<Account, Long> {

    List<Account> findByOwnerEmailOrderByCreatedAtAscIdAsc(String email);

    long countByOwnerEmail(String email);

    boolean existsByAccountNumber(String accountNumber);

    @EntityGraph(attributePaths = "owner")
    Optional<Account> findByAccountNumber(String accountNumber);

    /** Locks the row until the transaction ends, so concurrent operations wait for each other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.accountNumber = :accountNumber")
    Optional<Account> findForUpdate(String accountNumber);

    @EntityGraph(attributePaths = "owner")
    List<Account> findAllByOrderByCreatedAtDescIdDesc();

    @Query("select coalesce(sum(a.balance), 0) from Account a")
    BigDecimal sumBalances();
}
