package test;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.entity.CheckingAccount;
import com.company.MiniBankByUsingSpring.accounts.entity.SavingsAccount;
import com.company.MiniBankByUsingSpring.accounts.exception.InsufficientBalanceException;
import com.company.MiniBankByUsingSpring.accounts.exception.InvalidAccountException;
import com.company.MiniBankByUsingSpring.accounts.exception.InvalidAmountException;
import com.company.MiniBankByUsingSpring.accounts.exception.WithdrawalLimitExceededException;
import com.company.MiniBankByUsingSpring.accounts.repository.AccountRepository;
import com.company.MiniBankByUsingSpring.accounts.service.impl.AccountServiceImpl;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.repository.CustomerRepository;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    private static final ZoneId TEST_ZONE = ZoneId.of("UTC");
    private static final Clock DAYTIME_CLOCK =
            Clock.fixed(Instant.parse("2027-01-01T14:00:00Z"), TEST_ZONE);
    private static final Clock NIGHT_CLOCK =
            Clock.fixed(Instant.parse("2027-01-01T02:30:00Z"), TEST_ZONE);
    private static final Clock SIX_AM_CLOCK =
            Clock.fixed(Instant.parse("2027-01-01T06:00:00Z"), TEST_ZONE);
    private static final LocalDate TEST_DATE = LocalDate.of(2027, 1, 1);

    @Mock
    private TransactionServiceInter transactionService;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AccountRepository accountRepository;

    private AccountServiceImpl accountService;

    @BeforeEach
    void setUp() {
        accountService = new AccountServiceImpl(
                transactionService, customerRepository, accountRepository, DAYTIME_CLOCK);
    }

    @Test
    void createAccount_ShouldCreateSavingsOrCheckingAccount() {
        Accounts savings = accountService.createAccount("SAVINGS", new BigDecimal("100.00"));
        Accounts checking = accountService.createAccount("CHECKING", BigDecimal.ZERO);

        assertInstanceOf(SavingsAccount.class, savings);
        assertEquals(0, new BigDecimal("100.00").compareTo(savings.getBalance()));
        assertInstanceOf(CheckingAccount.class, checking);
        assertEquals(0, BigDecimal.ZERO.compareTo(checking.getBalance()));
    }

    @Test
    void createAccount_ShouldThrowException_WhenBalanceIsNullOrNegative() {
        assertThrows(InvalidAmountException.class,
                () -> accountService.createAccount("CHECKING", null));
        assertThrows(InvalidAmountException.class,
                () -> accountService.createAccount("SAVINGS", new BigDecimal("-1.00")));
    }

    @Test
    void deleteAccount_ShouldDeleteOnlyWhenZeroBalanceAndNoTransactionHistory() {
        Accounts emptyAccount = new CheckingAccount(BigDecimal.ZERO);
        emptyAccount.setId("ACC-EMPTY");

        when(accountRepository.findById("ACC-EMPTY")).thenReturn(Optional.of(emptyAccount));
        when(transactionService.hasTransactionsForAccount("ACC-EMPTY")).thenReturn(false);
        when(accountRepository.findById("MISSING")).thenReturn(Optional.empty());

        assertTrue(accountService.deleteAccount("ACC-EMPTY"));
        assertFalse(accountService.deleteAccount("MISSING"));

        verify(accountRepository).delete(emptyAccount);
    }

    @Test
    void deleteAccount_ShouldRejectWhenBalanceRemainingOrTransactionsExist() {
        Accounts fundedAccount = new CheckingAccount(new BigDecimal("25.00"));
        fundedAccount.setId("ACC-FUNDED");
        when(accountRepository.findById("ACC-FUNDED")).thenReturn(Optional.of(fundedAccount));

        assertThrows(IllegalStateException.class, () -> accountService.deleteAccount("ACC-FUNDED"));

        Accounts accountWithHistory = new CheckingAccount(BigDecimal.ZERO);
        accountWithHistory.setId("ACC-HISTORY");
        when(accountRepository.findById("ACC-HISTORY")).thenReturn(Optional.of(accountWithHistory));
        when(transactionService.hasTransactionsForAccount("ACC-HISTORY")).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> accountService.deleteAccount("ACC-HISTORY"));
        verify(accountRepository, never()).delete(any());
    }

    @Test
    void findAccountById_ShouldReturnAccountOrThrowInvalidAccountException() {
        Accounts acc = new CheckingAccount(BigDecimal.TEN);
        acc.setId("ACC-1");
        when(accountRepository.findById("ACC-1")).thenReturn(Optional.of(acc));
        when(accountRepository.findById("MISSING")).thenReturn(Optional.empty());

        assertEquals("ACC-1", accountService.findAccountById("ACC-1").getId());
        assertThrows(InvalidAccountException.class, () -> accountService.findAccountById("MISSING"));
    }

    @Test
    void deposit_ShouldIncreaseBalanceAndValidateInput() {
        Accounts acc = new CheckingAccount(new BigDecimal("500.00"));

        accountService.deposit(acc, new BigDecimal("150.00"));
        assertEquals(0, new BigDecimal("650.00").compareTo(acc.getBalance()));

        assertThrows(InvalidAccountException.class, () -> accountService.deposit(null, BigDecimal.TEN));
        assertThrows(InvalidAmountException.class, () -> accountService.deposit(acc, null));
        assertThrows(InvalidAmountException.class, () -> accountService.deposit(acc, BigDecimal.ZERO));
    }

    @Test
    void withdraw_ShouldDecreaseBalanceAndValidateFunds() {
        Accounts acc = new CheckingAccount(new BigDecimal("500.00"));

        accountService.withdraw(acc, new BigDecimal("100.00"));
        assertEquals(0, new BigDecimal("400.00").compareTo(acc.getBalance()));

        assertThrows(InsufficientBalanceException.class,
                () -> accountService.withdraw(acc, new BigDecimal("500.00")));
        assertThrows(InvalidAmountException.class,
                () -> accountService.withdraw(acc, new BigDecimal("-10.00")));
    }

    @Test
    void transfer_ShouldMoveMoneyAndRecordTransaction() {
        Accounts from = new CheckingAccount(new BigDecimal("500.00"));
        from.setId("IBAN_FROM");
        Accounts to = new CheckingAccount(new BigDecimal("200.00"));
        to.setId("IBAN_TO");

        Transaction tx = new Transaction();
        when(accountRepository.findById("IBAN_FROM")).thenReturn(Optional.of(from));
        when(accountRepository.findById("IBAN_TO")).thenReturn(Optional.of(to));
        when(transactionService.createTransaction(from, "IBAN_TO", new BigDecimal("100.00"), "Rent"))
                .thenReturn(tx);

        boolean result = accountService.transfer("IBAN_FROM", "IBAN_TO", new BigDecimal("100.00"), "Rent");

        assertTrue(result);
        assertEquals(0, new BigDecimal("400.00").compareTo(from.getBalance()));
        assertEquals(0, new BigDecimal("300.00").compareTo(to.getBalance()));
        verify(transactionService).addTransaction(tx);
    }

    @Test
    void transfer_ShouldRejectSelfTransferAndNullAmount() {
        assertThrows(InvalidAccountException.class,
                () -> accountService.transfer("SAME_IBAN", "SAME_IBAN", BigDecimal.TEN, "Self"));
        assertThrows(InvalidAmountException.class,
                () -> accountService.transfer("IBAN_1", "IBAN_2", null, "Null"));
        verifyNoInteractions(accountRepository, transactionService);
    }

    @Test
    void quickTransfer_ShouldSkipDestinationAccountAndUseAnotherFundedAccount() {
        Accounts destinationOwnedBySameUser = new CheckingAccount(new BigDecimal("900.00"));
        destinationOwnedBySameUser.setId("IBAN_DEST");

        Accounts otherOwnedAccount = new CheckingAccount(new BigDecimal("300.00"));
        otherOwnedAccount.setId("IBAN_SRC");

        when(accountRepository.findAllByCustomerId("CUST-1"))
                .thenReturn(List.of(destinationOwnedBySameUser, otherOwnedAccount));
        when(accountRepository.findById("IBAN_SRC")).thenReturn(Optional.of(otherOwnedAccount));
        when(accountRepository.findById("IBAN_DEST")).thenReturn(Optional.of(destinationOwnedBySameUser));
        when(transactionService.createTransaction(
                otherOwnedAccount, "IBAN_DEST", new BigDecimal("100.00"), "Quick Transfer"))
                .thenReturn(new Transaction());

        assertTrue(accountService.quickTransfer("CUST-1", "IBAN_DEST", new BigDecimal("100.00")));
        assertEquals(0, new BigDecimal("200.00").compareTo(otherOwnedAccount.getBalance()));
        assertEquals(0, new BigDecimal("1000.00").compareTo(destinationOwnedBySameUser.getBalance()));
    }

    @Test
    void quickTransfer_ShouldThrowException_WhenInsufficientFundsOrInvalidAmount() {
        Accounts lowFunds = new CheckingAccount(new BigDecimal("50.00"));
        lowFunds.setId("IBAN_1");
        when(accountRepository.findAllByCustomerId("CUST-1")).thenReturn(List.of(lowFunds));

        assertThrows(InsufficientBalanceException.class,
                () -> accountService.quickTransfer("CUST-1", "IBAN_2", new BigDecimal("100.00")));
        assertThrows(InvalidAmountException.class,
                () -> accountService.quickTransfer("CUST-1", "IBAN_2", BigDecimal.ZERO));
    }

    @Test
    void findAccountsWithCustomerByIds_ShouldReturnEmpty_WhenIdsEmpty() {
        assertTrue(accountService.findAccountsWithCustomerByIds(Set.of()).isEmpty());
        assertTrue(accountService.findAccountsWithCustomerByIds(null).isEmpty());
        verifyNoInteractions(accountRepository);
    }

    @Test
    void getAccountIds_ShouldHandleNullCustomerSafely() {
        assertTrue(accountService.getAccountIds(null).isEmpty());

        Customers customer = new Customers();
        Accounts acc = new CheckingAccount(BigDecimal.TEN);
        acc.setId("IBAN_1");
        customer.setAccounts(List.of(acc));

        assertEquals(List.of("IBAN_1"), accountService.getAccountIds(customer));
    }

    @Test
    void savingsWithdraw_ShouldBlockBetweenMidnightAndSixAm_WhileAllowingCheckingAndSixAmBoundary() {
        AccountServiceImpl nightService = new AccountServiceImpl(
                transactionService, customerRepository, accountRepository, NIGHT_CLOCK);

        Accounts savings = new SavingsAccount(new BigDecimal("1000.00"));
        savings.setId("SAV-1");

        WithdrawalLimitExceededException ex = assertThrows(
                WithdrawalLimitExceededException.class,
                () -> nightService.withdraw(savings, new BigDecimal("50.00")));
        assertTrue(ex.getMessage().contains("00:00 and 06:00"));
        assertEquals(0, new BigDecimal("1000.00").compareTo(savings.getBalance()));

        // CheckingAccount remains unrestricted 24/7
        Accounts checking = new CheckingAccount(new BigDecimal("500.00"));
        nightService.withdraw(checking, new BigDecimal("100.00"));
        assertEquals(0, new BigDecimal("400.00").compareTo(checking.getBalance()));

        // At exactly 06:00, SavingsAccount withdrawals are open
        AccountServiceImpl sixAmService = new AccountServiceImpl(
                transactionService, customerRepository, accountRepository, SIX_AM_CLOCK);
        when(transactionService.getDailyWithdrawnAmount("SAV-1", TEST_DATE)).thenReturn(BigDecimal.ZERO);
        sixAmService.withdraw(savings, new BigDecimal("100.00"));
        assertEquals(0, new BigDecimal("900.00").compareTo(savings.getBalance()));
    }

    @Test
    void savingsTransfer_ShouldChargeTwoPercentOnlyOnExcessAbove500() {
        Accounts savingsFrom = new SavingsAccount(new BigDecimal("3500.00"));
        savingsFrom.setId("SAV_FROM");
        Accounts checkingTo = new CheckingAccount(new BigDecimal("100.00"));
        checkingTo.setId("CHK_TO");

        Transaction tx = new Transaction();
        when(accountRepository.findById("SAV_FROM")).thenReturn(Optional.of(savingsFrom));
        when(accountRepository.findById("CHK_TO")).thenReturn(Optional.of(checkingTo));
        when(transactionService.getDailyWithdrawnAmount("SAV_FROM", TEST_DATE)).thenReturn(BigDecimal.ZERO);
        when(transactionService.createTransaction(
                savingsFrom, "CHK_TO", new BigDecimal("600.00"), "Laptop (Fee: 2.00 AZN)"))
                .thenReturn(tx);

        boolean result = accountService.transfer("SAV_FROM", "CHK_TO", new BigDecimal("600.00"), "Laptop");

        assertTrue(result);
        // 600 + (600 - 500) * 2% = 602.00 deducted from sender; recipient receives full 600.00
        assertEquals(0, new BigDecimal("2898.00").compareTo(savingsFrom.getBalance()));
        assertEquals(0, new BigDecimal("700.00").compareTo(checkingTo.getBalance()));
        verify(transactionService).addTransaction(tx);
    }

    @Test
    void savingsWithdraw_ShouldChargeZeroFeeAtOrBelow500() {
        Accounts savings = new SavingsAccount(new BigDecimal("3000.00"));
        savings.setId("SAV-500");
        when(transactionService.getDailyWithdrawnAmount("SAV-500", TEST_DATE)).thenReturn(BigDecimal.ZERO);

        accountService.withdraw(savings, new BigDecimal("500.00"));

        assertEquals(0, new BigDecimal("2500.00").compareTo(savings.getBalance()));
    }

    @Test
    void savingsWithdraw_ShouldEnforceDailyTwentyPercentLimitAcrossCumulativeWithdrawals() {
        // Opening balance today = 880.00 + 120.00 = 1000.00 -> daily 20% limit = 200.00 -> remaining = 80.00
        Accounts savings = new SavingsAccount(new BigDecimal("880.00"));
        savings.setId("SAV-DAILY");
        when(transactionService.getDailyWithdrawnAmount("SAV-DAILY", TEST_DATE))
                .thenReturn(new BigDecimal("120.00"));

        assertThrows(WithdrawalLimitExceededException.class,
                () -> accountService.withdraw(savings, new BigDecimal("80.01")));
        assertEquals(0, new BigDecimal("880.00").compareTo(savings.getBalance()));

        accountService.withdraw(savings, new BigDecimal("80.00"));
        assertEquals(0, new BigDecimal("800.00").compareTo(savings.getBalance()));
    }

    @Test
    void savingsWithdraw_ShouldAllowFullBalanceWithdrawal_WhenBalanceBelow50() {
        Accounts smallSavings = new SavingsAccount(new BigDecimal("45.00"));
        smallSavings.setId("SAV-SMALL");
        when(transactionService.getDailyWithdrawnAmount("SAV-SMALL", TEST_DATE)).thenReturn(BigDecimal.ZERO);

        accountService.withdraw(smallSavings, new BigDecimal("45.00"));
        assertEquals(0, BigDecimal.ZERO.compareTo(smallSavings.getBalance()));

        // At exactly 50.00, the 20% rule applies (max 10.00)
        Accounts fiftySavings = new SavingsAccount(new BigDecimal("50.00"));
        fiftySavings.setId("SAV-50");
        when(transactionService.getDailyWithdrawnAmount("SAV-50", TEST_DATE)).thenReturn(BigDecimal.ZERO);

        assertThrows(WithdrawalLimitExceededException.class,
                () -> accountService.withdraw(fiftySavings, new BigDecimal("20.00")));
    }

    @Test
    void quickTransfer_ShouldPreferCheckingAccountOverSavingsAccount() {
        Accounts savingsFirst = new SavingsAccount(new BigDecimal("2000.00"));
        savingsFirst.setId("IBAN_SAV");
        Accounts checkingSecond = new CheckingAccount(new BigDecimal("500.00"));
        checkingSecond.setId("IBAN_CHK");
        Accounts destination = new CheckingAccount(new BigDecimal("50.00"));
        destination.setId("IBAN_DEST");

        when(accountRepository.findAllByCustomerId("CUST-1"))
                .thenReturn(List.of(savingsFirst, checkingSecond));
        when(accountRepository.findById("IBAN_CHK")).thenReturn(Optional.of(checkingSecond));
        when(accountRepository.findById("IBAN_DEST")).thenReturn(Optional.of(destination));
        when(transactionService.createTransaction(
                checkingSecond, "IBAN_DEST", new BigDecimal("300.00"), "Quick Transfer"))
                .thenReturn(new Transaction());

        assertTrue(accountService.quickTransfer("CUST-1", "IBAN_DEST", new BigDecimal("300.00")));
        assertEquals(0, new BigDecimal("2000.00").compareTo(savingsFirst.getBalance()));
        assertEquals(0, new BigDecimal("200.00").compareTo(checkingSecond.getBalance()));
    }

    @Test
    void openAccountForCustomer_ShouldOpenWithZeroBalance_WhenNoInitialDepositProvided() {
        Customers customer = new Customers();
        customer.setCustomerId("CUST-1");

        Accounts created = accountService.openAccountForCustomer(customer, "SAVINGS", BigDecimal.ZERO, null);

        assertInstanceOf(SavingsAccount.class, created);
        assertEquals(0, BigDecimal.ZERO.compareTo(created.getBalance()));
        assertEquals(customer, created.getCustomer());
        verify(customerRepository).save(customer);
        verifyNoInteractions(accountRepository, transactionService);
    }

    @Test
    void openAccountForCustomer_ShouldRejectFreeMoney_WhenDepositProvidedWithoutSourceAccount() {
        Customers customer = new Customers();
        customer.setCustomerId("CUST-1");

        assertThrows(IllegalArgumentException.class,
                () -> accountService.openAccountForCustomer(
                        customer, "CHECKING", new BigDecimal("500.00"), "  "));

        verifyNoInteractions(customerRepository, transactionService);
    }

    @Test
    void openAccountForCustomer_ShouldTransferFromOwnedSourceAccount_WhenFunded() {
        Customers customer = new Customers();
        customer.setCustomerId("CUST-1");

        Accounts sourceChecking = new CheckingAccount(new BigDecimal("400.00"));
        sourceChecking.setId("SRC-IBAN");
        sourceChecking.setCustomer(customer);

        Transaction tx = new Transaction();
        when(accountRepository.findById("SRC-IBAN")).thenReturn(Optional.of(sourceChecking));
        when(transactionService.createTransaction(
                eq(sourceChecking), anyString(), eq(new BigDecimal("150.00")), eq("Initial deposit to new account")))
                .thenReturn(tx);

        Accounts created = accountService.openAccountForCustomer(
                customer, "SAVINGS", new BigDecimal("150.00"), "SRC-IBAN");

        assertInstanceOf(SavingsAccount.class, created);
        assertEquals(0, new BigDecimal("250.00").compareTo(sourceChecking.getBalance()));
        assertEquals(0, new BigDecimal("150.00").compareTo(created.getBalance()));
        verify(customerRepository).save(customer);
        verify(transactionService).addTransaction(tx);
    }
}
