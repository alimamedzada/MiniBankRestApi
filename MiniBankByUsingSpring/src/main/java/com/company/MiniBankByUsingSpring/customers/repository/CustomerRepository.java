package com.company.MiniBankByUsingSpring.customers.repository;

import com.company.MiniBankByUsingSpring.customers.entity.Customers;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface CustomerRepository extends JpaRepository<Customers, String> {

    @Query("SELECT c from Customers c where c.username = :username")
    Customers findCustomerByUsername(@Param("username") String username);

    @Query("SELECT COALESCE(SUM(a.balance), 0) FROM Accounts a WHERE a.customer.customerId = :customerId")
    BigDecimal findTotalBalanceByCustomerId(@Param("customerId") String customerId);

}
