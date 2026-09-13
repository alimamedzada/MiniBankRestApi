package com.company.MiniBankByUsingSpring.accounts.service.impl;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.accounts.entity.CheckingAccount;
import com.company.MiniBankByUsingSpring.accounts.entity.SavingsAccount;
import com.company.MiniBankByUsingSpring.accounts.exception.InsufficientBalanceException;
import com.company.MiniBankByUsingSpring.accounts.exception.InvalidAccountException;
import com.company.MiniBankByUsingSpring.accounts.exception.InvalidAmountException;
import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountOperationsInter;
import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountServiceInter;
import com.company.MiniBankByUsingSpring.accounts.repository.AccountRepository;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.repository.CustomerRepository;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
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
    public Accounts createAccount(String accountType,
                                  BigDecimal balance) {
        Accounts account;

        if (accountType.equalsIgnoreCase("SAVINGS")) {
            account = new SavingsAccount(balance);
        } else {
            account = new CheckingAccount(balance);
        }

        account.setBalance(balance);

        return account;
    }


    @Override
    public boolean deleteAccount(String id) {
        if (aRepo.findById(id).isEmpty()) {
            return false;
        }
        aRepo.deleteById(id);
        return true;
    }

    @Override
    public Accounts findAccountById(String id) {
        return aRepo.findById(id).orElseThrow(
                () -> new InvalidAccountException("Account not found!")
        );
    }

    @Override
    public List<Accounts> findAllByCustomerId(String customerId) {
        return aRepo.findAllByCustomerId(customerId);
    }

    @Override
    public void deposit(Accounts acc, BigDecimal amount) {
        if (acc == null) {
            throw new InvalidAccountException("account not found!");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException(
                    "The amount cannot be zero or negative!");
        }
        acc.setBalance(acc.getBalance().add(amount));

    }

    @Override
    public void withdraw(Accounts acc, BigDecimal amount) {
        if (acc == null) {
            throw new InvalidAccountException("account not found!");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException("The amount can't be negative!");
        }
        if (amount.compareTo(acc.getBalance()) > 0) {
            throw new InsufficientBalanceException(
                    "You don't have enough balance in your account!"
                            + acc.getBalance());
        }
        acc.setBalance(acc.getBalance().subtract(amount));
    }

    @Override
    public boolean transfer(String from, String to, BigDecimal amount,
                            String description) {
        Accounts toAcc = findAccountById(to);
        Accounts fromAcc = findAccountById(from);
        if (fromAcc == null) {
            throw new InvalidAccountException("Sender account not found!");
        }
        if (toAcc == null) {
            throw new InvalidAccountException("Reciever account not found!");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException("Transfer amount must be positive!");
        }
        if (amount.compareTo(fromAcc.getBalance()) > 0) {
            throw new InsufficientBalanceException(
                    "Insufficent Balance! Your balance: " + fromAcc.getBalance());
        }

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
        List<Accounts> accounts = aRepo.findAllByCustomerId(customerId);

        Accounts sourceAccount = null;
        for (Accounts acc : accounts) {
            if (acc.getBalance().compareTo(amount) >= 0) {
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

    public List<String> getAccountIds(Customers customer) {
        List<String> myAccountIds = new ArrayList<>();
        for (Accounts acc : customer.getAccounts()) {
            myAccountIds.add(acc.getId());
        }
        return myAccountIds;
    }

}