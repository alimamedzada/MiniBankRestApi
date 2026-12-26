package test;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.entity.CheckingAccount;
import com.company.MiniBankByUsingSpring.accounts.entity.SavingsAccount;
import com.company.MiniBankByUsingSpring.accounts.exception.InsufficientBalanceException;
import com.company.MiniBankByUsingSpring.accounts.exception.InvalidAccountException;
import com.company.MiniBankByUsingSpring.accounts.exception.InvalidAmountException;
import com.company.MiniBankByUsingSpring.accounts.repository.AccountRepository;
import com.company.MiniBankByUsingSpring.accounts.service.impl.AccountServiceImpl;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.repository.CustomerRepository;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private TransactionServiceInter transactionService;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountServiceImpl accountService;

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
    void deleteAccount_ShouldCheckExistenceBeforeDeleting() {
        when(accountRepository.existsById("ACC-1")).thenReturn(true);
        when(accountRepository.existsById("MISSING")).thenReturn(false);

        assertTrue(accountService.deleteAccount("ACC-1"));
        assertFalse(accountService.deleteAccount("MISSING"));

        verify(accountRepository).deleteById("ACC-1");
        verify(accountRepository, never()).deleteById("MISSING");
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
}
