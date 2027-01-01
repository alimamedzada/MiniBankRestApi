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
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class AccountServiceImpl implements AccountServiceInter, AccountOperationsInter {

    private final TransactionServiceInter transactionService;
    private final CustomerRepository cRepo;
    private final AccountRepository aRepo;
    private final Clock clock;

    public AccountServiceImpl(TransactionServiceInter transactionService,
                              CustomerRepository cRepo,
                              AccountRepository aRepo,
                              Clock clock) {
        this.transactionService = transactionService;
        this.cRepo = cRepo;
        this.aRepo = aRepo;
        this.clock = clock != null ? clock : Clock.systemDefaultZone();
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
    public Accounts openAccountForCustomer(
            Customers customer,
            String accountType,
            BigDecimal initialDeposit,
            String sourceAccountId) {
        if (customer == null) {
            throw new InvalidAuthenticationException("Customer not found!");
        }
        if (initialDeposit != null && initialDeposit.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidAmountException("Initial deposit cannot be negative!");
        }

        Accounts newAccount = createAccount(accountType, BigDecimal.ZERO);

        if (initialDeposit == null || initialDeposit.compareTo(BigDecimal.ZERO) == 0) {
            addAccountToCustomer(customer, newAccount);
            return newAccount;
        }

        if (sourceAccountId == null || sourceAccountId.isBlank()) {
            throw new IllegalArgumentException(
                    "A source account is required when opening an account with an initial deposit.");
        }

        Accounts sourceAccount = findAccountById(sourceAccountId.trim());
        if (sourceAccount.getCustomer() == null
                || customer.getCustomerId() == null
                || !customer.getCustomerId().equals(sourceAccount.getCustomer().getCustomerId())) {
            throw new IllegalArgumentException("Source account does not belong to the authenticated customer.");
        }

        BigDecimal fee = sourceAccount.calculateWithdrawalFee(initialDeposit);
        withdraw(sourceAccount, initialDeposit);
        deposit(newAccount, initialDeposit);
        addAccountToCustomer(customer, newAccount);

        String description = "Initial deposit to new account";
        if (fee.compareTo(BigDecimal.ZERO) > 0) {
            description = description + " (Fee: " + fee + " AZN)";
        }
        Transaction tx = transactionService.createTransaction(
                sourceAccount, newAccount.getId(), initialDeposit, description);
        transactionService.addTransaction(tx);

        return newAccount;
    }

    @Override
    public boolean deleteAccount(String id) {
        Optional<Accounts> accountOpt = aRepo.findById(id);
        if (accountOpt.isEmpty()) {
            return false;
        }
        Accounts account = accountOpt.get();
        if (account.getBalance() != null && account.getBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException("Cannot delete an account with a remaining balance.");
        }
        if (transactionService.hasTransactionsForAccount(id)) {
            throw new IllegalStateException("Cannot delete an account with existing transaction history.");
        }
        aRepo.delete(account);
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

        LocalDateTime now = LocalDateTime.now(clock);
        acc.validateWithdrawalTime(now);

        BigDecimal fee = acc.calculateWithdrawalFee(amount);
        BigDecimal totalDeduction = amount.add(fee);

        if (totalDeduction.compareTo(acc.getBalance()) > 0) {
            if (fee.compareTo(BigDecimal.ZERO) > 0) {
                throw new InsufficientBalanceException(
                        "Insufficient balance! Required (including " + fee + " AZN fee): "
                                + totalDeduction + ", available: " + acc.getBalance());
            }
            throw new InsufficientBalanceException(
                    "Insufficient balance! Available balance: " + acc.getBalance());
        }

        if (acc.requiresDailyWithdrawalHistory()) {
            BigDecimal todayWithdrawn = transactionService.getDailyWithdrawnAmount(
                    acc.getId(), now.toLocalDate());
            acc.validateDailyWithdrawalLimit(amount, todayWithdrawn);
        }

        acc.setBalance(acc.getBalance().subtract(totalDeduction));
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

        BigDecimal fee = fromAcc.calculateWithdrawalFee(amount);
        withdraw(fromAcc, amount);
        deposit(toAcc, amount);

        String effectiveDescription = description;
        if (fee.compareTo(BigDecimal.ZERO) > 0) {
            String baseDescription = (description == null || description.isBlank())
                    ? "Savings Transfer"
                    : description.trim();
            effectiveDescription = baseDescription + " (Fee: " + fee + " AZN)";
        }

        Transaction t = transactionService.createTransaction(
                fromAcc,
                to,
                amount,
                effectiveDescription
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

        Accounts sourceAccount = accounts.stream()
                .filter(acc -> !acc.getId().equals(toIban))
                .filter(acc -> acc.getBalance().compareTo(amount.add(acc.calculateWithdrawalFee(amount))) >= 0)
                .min(Comparator.comparing(Accounts::requiresDailyWithdrawalHistory))
                .orElse(null);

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