package com.company.MiniBankByUsingSpring.accounts.service.inter;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface AccountServiceInter {

    Accounts createAccount(String accountType, BigDecimal balance);

    Accounts openAccountForCustomer(Customers customer, String accountType, BigDecimal initialDeposit, String sourceAccountId);

    boolean deleteAccount(String id);

    Accounts findAccountById(String id);

    boolean transfer(String from, String to, BigDecimal amount, String description);

    List<Accounts> findAllByCustomerId(String customerId);

    List<Accounts> findAccountsWithCustomerByIds(Collection<String> ids);

    boolean quickTransfer(String customerId, String toIban, BigDecimal amount);

    void addAccountToCustomer(Customers customer, Accounts acc);

    List<String> getAccountIds(Customers customer);
}