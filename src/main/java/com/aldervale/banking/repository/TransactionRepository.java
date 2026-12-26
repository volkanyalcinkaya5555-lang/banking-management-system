package com.aldervale.banking.repository;

import com.aldervale.banking.entity.Transaction;
import com.aldervale.banking.entity.TransactionType;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /** History of all accounts of a customer. A null filter means "any". */
    @EntityGraph(attributePaths = "account")
    @Query("""
            select t from Transaction t
            where t.account.owner.email = :email
              and (:accountNumber is null or t.account.accountNumber = :accountNumber)
              and (:type is null or t.type = :type)
            order by t.createdAt desc, t.id desc
            """)
    Page<Transaction> findHistory(String email, String accountNumber, TransactionType type, Pageable pageable);

    @Query("""
            select new com.aldervale.banking.repository.CategoryTotal(
                year(t.createdAt), month(t.createdAt), t.category, sum(t.amount))
            from Transaction t
            where t.account.owner.email = :email
              and t.createdAt >= :from and t.createdAt < :to
            group by year(t.createdAt), month(t.createdAt), t.category
            """)
    List<CategoryTotal> sumByMonthAndCategory(String email, LocalDateTime from, LocalDateTime to);

    @EntityGraph(attributePaths = "account.owner")
    @Query("select t from Transaction t order by t.createdAt desc, t.id desc")
    List<Transaction> findLatest(Pageable pageable);
}
