package com.company.MiniBankByUsingSpring.transaction.service.impl;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.repository.CustomerRepository;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.transaction.repository.TransactionRepository;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
    @Transactional(readOnly = true)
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
        if (!tRepository.existsById(tId)) {
            return false;
        }
        tRepository.deleteById(tId);
        return true;
    }

    @Override
    public boolean updateTransaction(Transaction t) {
        tRepository.save(t);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Transaction> getAllTransactions() {
        return tRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Transaction> getTransactionsByCustomerId(String customerId) {
        return tRepository.findAllByCustomerId(customerId, Pageable.unpaged());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Transaction> getRecentTransactionsByCustomerId(
            String customerId, int limit) {
        return tRepository.findAllByCustomerId(customerId, Pageable.ofSize(limit));
    }

    @Override
    public String resolveTransactionType(String from, String to, List<Accounts> accounts) {
        Set<String> accountIds = new HashSet<>();
        if (accounts != null) {
            for (Accounts acc : accounts) {
                if (acc != null && acc.getId() != null) {
                    accountIds.add(acc.getId());
                }
            }
        }
        boolean isFromMe = from != null && accountIds.contains(from);
        boolean isToMe = to != null && accountIds.contains(to);

        if (isFromMe && isToMe) {
            return "INTERNAL";
        } else if (isFromMe) {
            return "OUTGOING";
        } else {
            return "INCOMING";
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Transaction> getCustomerRecentTransactions(Customers customerPrincipal) {
        if (customerPrincipal == null) {
            throw new InvalidAuthenticationException("Customer not found!");
        }
        Customers customer = cRepository.findCustomerByUsername(customerPrincipal.getUsername());
        if (customer == null) {
            throw new InvalidAuthenticationException("Customer not found!");
        }
        return getRecentTransactionsByCustomerId(customer.getCustomerId(), 5);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getDailyWithdrawnAmount(String accountId, LocalDate date) {
        if (accountId == null || accountId.isBlank() || date == null) {
            return BigDecimal.ZERO;
        }
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();
        BigDecimal sum = tRepository.sumOutgoingAmountByAccountAndDateRange(accountId, startOfDay, endOfDay);
        return sum != null ? sum : BigDecimal.ZERO;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasTransactionsForAccount(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            return false;
        }
        return tRepository.existsByAccountId(accountId);
    }
}
