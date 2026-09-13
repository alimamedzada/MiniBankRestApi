package com.company.MiniBankByUsingSpring.transaction.service.impl;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.repository.CustomerRepository;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.transaction.repository.TransactionRepository;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class TransactionServiceImpl implements TransactionServiceInter {
    private final TransactionRepository tRepository;
    private final CustomerRepository cRepository;

    public TransactionServiceImpl(TransactionRepository transactionRepository, CustomerRepository cRepository) {
        this.tRepository = transactionRepository;
        this.cRepository = cRepository;
    }


    @Override
    public Transaction createTransaction(Accounts fromAccount, String toIban,
                                         BigDecimal amount, String description) {

        Transaction t = new Transaction();
        t.setFromAccount(fromAccount);
        t.setAmount(amount);
        t.setDescription(description);
        t.setToIban(toIban);
        return t;
    }

    @Override
    public List<Transaction> getTransactionsByAccountId(String accountId) {
        return tRepository.findByAccountId(accountId);
    }

    @Override
    public boolean addTransaction(Transaction t) {
        tRepository.save(t);
        return true;
    }

    @Override
    public boolean deleteTransactionById(String tId) {
        tRepository.deleteById(tId);
        return true;
    }

    @Override
    public boolean updateTransaction(Transaction t) {
        tRepository.save(t);
        return true;
    }

    @Override
    public List<Transaction> getAllTransactions() {
        return tRepository.findAll();
    }

    @Override
    public List<Transaction> getTransactionsByCustomerId(String customerId) {
        return tRepository.findAllByCustomerId(customerId);
    }

    @Override
    public List<Transaction> getRecentTransactionsByCustomerId(
            String customerId, int limit) {
        return tRepository.findCustomerTransactionHistory(customerId, Pageable.ofSize(limit));
    }

    public String resolveTransactionType(String from, String to, List<Accounts> accounts) {
        List<String> accountIds = new ArrayList<>();
        for (Accounts ids : accounts) {
            accountIds.add(ids.getId());
        }
        boolean isFromMe = accountIds.contains(from);
        boolean isToMe = accountIds.contains(to);

        if (isFromMe && isToMe) {
            return "INTERNAL";
        } else if (isFromMe) {
            return "OUTGOING";
        } else {
            return "INCOMING";
        }
    }

    public List<Transaction> getCustomerRecentTransactions(Customers customerPrincipal) {
        Customers customer = cRepository.findCustomerByUsername(customerPrincipal.getUsername());

        return (getRecentTransactionsByCustomerId(customerPrincipal.getCustomerId(), 5));
    }
}
