package com.company.MiniBankByUsingSpring.customers.service.impl;

import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountServiceInter;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.repository.CustomerRepository;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.util.IdentifierUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class CustomerServiceImpl implements CustomerServiceInter {

    private final CustomerRepository cRepository;

    private final AccountServiceInter aService;


    public CustomerServiceImpl(CustomerRepository cRepository, AccountServiceInter aService) {
        this.cRepository = cRepository;
        this.aService = aService;
    }


    @Override
    public boolean addCustomer(Customers customer) {

        if (customer.getCustomerId() == null || customer.getCustomerId().isEmpty()) {
            String generatedId = IdentifierUtil.generateId(10);
            customer.setCustomerId(generatedId);
        }
        return addCustomer(customer, "CHECKING");
    }

    @Override
    public boolean addCustomer(Customers customer, String accountType) {

        if (customer.getCustomerId() == null || customer.getCustomerId().isEmpty()) {
            String generatedId = IdentifierUtil.generateId(10);
            customer.setCustomerId(generatedId);
        }
        Accounts acc = aService.createAccount(accountType, BigDecimal.ZERO);

        aService.addAccountToCustomer(customer, acc);
        return true;
    }

    @Override
    public boolean updateCustomer(Customers customer) {
        cRepository.save(customer);
        return true;
    }

    @Override
    public boolean deleteCustomerById(String id) {
        if (!cRepository.existsById(id)) {
            return false;
        }
        cRepository.deleteById(id);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public Customers getCustomerById(String id) {
        return cRepository.findById(id).orElseThrow(() -> new InvalidAuthenticationException("Customer not found!"));
    }

    @Override
    @Transactional(readOnly = true)
    public Customers findCustomerByUsername(String username) {
        return cRepository.findCustomerByUsername(username);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Customers> getAllCustomers() {
        return cRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalBalance(String customerId) {
        if (!cRepository.existsById(customerId)) {
            throw new InvalidAuthenticationException("Customer not found!");
        }
        BigDecimal totalBalance = cRepository.findTotalBalanceByCustomerId(customerId);
        return totalBalance != null ? totalBalance : BigDecimal.ZERO;
    }

    @Override
    public boolean changePassword(String username, String encodedNewPassword) {
        Customers c = cRepository.findCustomerByUsername(username);
        if (c == null) {
            throw new InvalidAuthenticationException("Customer not found!");
        }
        c.setPassword(encodedNewPassword);
        c.setHasLocalPassword(true);
        cRepository.save(c);
        return true;
    }
}
