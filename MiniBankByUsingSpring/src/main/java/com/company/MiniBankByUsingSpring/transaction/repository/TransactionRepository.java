package com.company.MiniBankByUsingSpring.transaction.repository;

import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, String> {

    @Query("SELECT t FROM Transaction t WHERE t.fromAccount.id = :accountId OR t.toIban = :accountId ORDER BY t.transactionDate DESC")
    List<Transaction> findByAccountId(@Param("accountId") String accountId);

    @Query("SELECT t FROM Transaction t WHERE t.fromAccount.customer.customerId = :customerId OR t.toIban IN (SELECT a.id FROM Accounts a WHERE a.customer.customerId = :customerId) ORDER BY t.transactionDate DESC")
    List<Transaction> findAllByCustomerId(@Param("customerId") String customerId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
            "WHERE t.fromAccount.id = :accountId " +
            "AND t.transactionDate >= :startOfDay " +
            "AND t.transactionDate < :endOfDay")
    BigDecimal sumOutgoingAmountByAccountAndDateRange(
            @Param("accountId") String accountId,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay);

    @Query("SELECT COUNT(t) > 0 FROM Transaction t WHERE t.fromAccount.id = :accountId OR t.toIban = :accountId")
    boolean existsByAccountId(@Param("accountId") String accountId);
}
