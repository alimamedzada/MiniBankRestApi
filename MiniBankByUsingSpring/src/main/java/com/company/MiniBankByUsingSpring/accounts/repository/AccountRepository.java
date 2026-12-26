package com.company.MiniBankByUsingSpring.accounts.repository;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AccountRepository extends JpaRepository<Accounts, String> {

    @Query("SELECT a from Accounts a where a.customer.customerId = :customerId")
    List<Accounts> findAllByCustomerId(@Param("customerId") String customerId);

    @Query("SELECT a FROM Accounts a JOIN FETCH a.customer WHERE a.id IN :ids")
    List<Accounts> findAllByIdInWithCustomer(@Param("ids") Collection<String> ids);
}
