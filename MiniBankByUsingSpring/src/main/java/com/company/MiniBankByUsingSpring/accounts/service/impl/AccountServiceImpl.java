package com.company.MiniBankByUsingSpring.accounts.service.impl;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.entity.CheckingAccount;
import com.company.MiniBankByUsingSpring.accounts.entity.SavingsAccount;
import com.company.MiniBankByUsingSpring.accounts.exception.InsufficientBalanceException;
import com.company.MiniBankByUsingSpring.accounts.exception.InvalidAccountException;
import com.company.MiniBankByUsingSpring.accounts.exception.InvalidAmountException;
import com.company.MiniBankByUsingSpring.accounts.repository.AccountRepository;
import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountOperationsInter;
import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountServiceInter;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.repository.CustomerRepository;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Service
@Transactional
public class AccountServiceImpl implements AccountServiceInter, AccountOperationsInter {

    private final TransactionServiceInter transactionService;
    private final CustomerRepository cRepo;
    private final AccountRepository aRepo;

    public AccountServiceImpl(TransactionServiceInter transactionService,
                              CustomerRepository cRepo,
                              AccountRepository aRepo) {
        this.transactionService = transactionService;
        this.cRepo = cRepo;
        this.aRepo = aRepo;
    }

    @Override
    public Accounts createAccount(String accountType, BigDecimal balance) {
        if (balance == null || balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidAmountException("Initial balance cannot be null or negative!");
        }

        Accounts account;
        if ("SAVINGS".equalsIgnoreCase(accountType)) {
            account = new SavingsAccount(balance);
        } else {
            account = new CheckingAccount(balance);
        }

        account.setBalance(balance);
        return account;
    }

    @Override
    public boolean deleteAccount(String id) {
        if (!aRepo.existsById(id)) {
            return false;
        }
        aRepo.deleteById(id);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public Accounts findAccountById(String id) {
        return aRepo.findById(id).orElseThrow(
                () -> new InvalidAccountException("Account not found!")
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<Accounts> findAllByCustomerId(String customerId) {
        return aRepo.findAllByCustomerId(customerId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Accounts> findAccountsWithCustomerByIds(Collection<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return aRepo.findAllByIdInWithCustomer(ids);
    }

    @Override
    public void deposit(Accounts acc, BigDecimal amount) {
        if (acc == null) {
            throw new InvalidAccountException("Account not found!");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException("The amount must be greater than zero!");
        }
        acc.setBalance(acc.getBalance().add(amount));
    }

    @Override
    public void withdraw(Accounts acc, BigDecimal amount) {
        if (acc == null) {
            throw new InvalidAccountException("Account not found!");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException("The amount must be greater than zero!");
        }
        if (amount.compareTo(acc.getBalance()) > 0) {
            throw new InsufficientBalanceException(
                    "Insufficient balance! Available balance: " + acc.getBalance());
        }
        acc.setBalance(acc.getBalance().subtract(amount));
    }

    @Override
    public boolean transfer(String from, String to, BigDecimal amount, String description) {
        if (from == null || from.isBlank() || to == null || to.isBlank()) {
            throw new InvalidAccountException("Sender and recipient account IDs are required!");
        }
        if (from.equals(to)) {
            throw new InvalidAccountException("Sender and recipient accounts cannot be the same!");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException("Transfer amount must be positive!");
        }

        Accounts fromAcc = findAccountById(from);
        Accounts toAcc = findAccountById(to);

        withdraw(fromAcc, amount);
        deposit(toAcc, amount);

        Transaction t = transactionService.createTransaction(
                fromAcc,
                to,
                amount,
                description
        );
        transactionService.addTransaction(t);

        return true;
    }

    @Override
    public boolean quickTransfer(String customerId, String toIban, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException("Transfer amount must be positive!");
        }

        List<Accounts> accounts = aRepo.findAllByCustomerId(customerId);

        Accounts sourceAccount = null;
        for (Accounts acc : accounts) {
            if (!acc.getId().equals(toIban) && acc.getBalance().compareTo(amount) >= 0) {
                sourceAccount = acc;
                break;
            }
        }
        if (sourceAccount != null) {
            transfer(sourceAccount.getId(), toIban, amount, "Quick Transfer");
        } else {
            throw new InsufficientBalanceException(
                    "None of your accounts had sufficient funds.");
        }
        return true;
    }

    @Override
    public void addAccountToCustomer(Customers customer, Accounts acc) {
        List<Accounts> accounts = customer.getAccounts();
        accounts.add(acc);
        customer.setAccounts(accounts);

        acc.setCustomer(customer);
        cRepo.save(customer);
    }

    @Override
    public List<String> getAccountIds(Customers customer) {
        List<String> myAccountIds = new ArrayList<>();
        if (customer == null || customer.getAccounts() == null) {
            return myAccountIds;
        }
        for (Accounts acc : customer.getAccounts()) {
            myAccountIds.add(acc.getId());
        }
        return myAccountIds;
    }
}