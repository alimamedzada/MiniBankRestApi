package com.company.MiniBankByUsingSpring.transaction.repository;

import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, String> {

    @Query("SELECT t from Transaction t where t.toIban= :toIban ORDER BY t.transactionDate DESC")
    List<Transaction> findByAccountId(@Param("toIban") String accountId);

    @Query("SELECT t FROM Transaction t WHERE t.fromAccount.customer.customerId= :customerId OR t.toIban IN (SELECT a.id FROM Accounts a WHERE a.customer.customerId = :customerId )ORDER BY t.transactionDate DESC")
    List<Transaction> findAllByCustomerId(@Param("customerId") String customerId);

    @Query("SELECT t from Transaction t where t.fromAccount.customer.customerId =:cId and t.toIban IN (select a.id from Accounts  a where a.customer.customerId =:cId) order by t.transactionDate DESC ")
    List<Transaction> findCustomerTransactionHistory(@Param("cId")String customerId, Pageable pageable);
}
