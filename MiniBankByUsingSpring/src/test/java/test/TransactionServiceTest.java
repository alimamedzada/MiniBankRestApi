package test;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.entity.CheckingAccount;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.repository.CustomerRepository;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.transaction.repository.TransactionRepository;
import com.company.MiniBankByUsingSpring.transaction.service.impl.TransactionServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    @Test
    void createTransaction_ShouldPopulateFieldsCorrectly() {
        Accounts fromAccount = new CheckingAccount(new BigDecimal("500.00"));
        fromAccount.setId("IBAN_FROM");

        Transaction result = transactionService.createTransaction(
                fromAccount, "IBAN_TO", new BigDecimal("100.00"), "Rent");

        assertEquals(fromAccount, result.getFromAccount());
        assertEquals("IBAN_TO", result.getToIban());
        assertEquals(0, new BigDecimal("100.00").compareTo(result.getAmount()));
        assertEquals("Rent", result.getDescription());
    }

    @Test
    void getTransactionsByAccountId_ShouldDelegateToRepository() {
        Transaction tx = new Transaction();
        tx.setId("TX-1");
        when(transactionRepository.findByAccountId("IBAN_1")).thenReturn(List.of(tx));

        List<Transaction> result = transactionService.getTransactionsByAccountId("IBAN_1");

        assertEquals(1, result.size());
        assertEquals("TX-1", result.get(0).getId());
        verify(transactionRepository).findByAccountId("IBAN_1");
    }

    @Test
    void deleteTransactionById_ShouldReturnTrue_WhenExists() {
        when(transactionRepository.existsById("TX-1")).thenReturn(true);

        boolean result = transactionService.deleteTransactionById("TX-1");

        assertTrue(result);
        verify(transactionRepository).deleteById("TX-1");
    }

    @Test
    void deleteTransactionById_ShouldReturnFalse_WhenDoesNotExist() {
        when(transactionRepository.existsById("MISSING")).thenReturn(false);

        boolean result = transactionService.deleteTransactionById("MISSING");

        assertFalse(result);
        verify(transactionRepository, never()).deleteById(anyString());
    }

    @Test
    void resolveTransactionType_ShouldClassifyInternalOutgoingAndIncoming() {
        Accounts acc1 = new CheckingAccount(BigDecimal.TEN);
        acc1.setId("MY_IBAN_1");
        Accounts acc2 = new CheckingAccount(BigDecimal.TEN);
        acc2.setId("MY_IBAN_2");
        List<Accounts> myAccounts = List.of(acc1, acc2);

        assertEquals("INTERNAL", transactionService.resolveTransactionType("MY_IBAN_1", "MY_IBAN_2", myAccounts));
        assertEquals("OUTGOING", transactionService.resolveTransactionType("MY_IBAN_1", "EXTERNAL_IBAN", myAccounts));
        assertEquals("INCOMING", transactionService.resolveTransactionType("EXTERNAL_IBAN", "MY_IBAN_1", myAccounts));
        assertEquals("INCOMING", transactionService.resolveTransactionType("EXTERNAL_IBAN", "MY_IBAN_1", null));
    }

    @Test
    void getTransactionsByCustomerId_ShouldUseUnpagedQuery() {
        Transaction tx = new Transaction();
        tx.setId("TX-ALL");
        when(transactionRepository.findAllByCustomerId("CUST000001", Pageable.unpaged()))
                .thenReturn(List.of(tx));

        List<Transaction> result = transactionService.getTransactionsByCustomerId("CUST000001");

        assertEquals(1, result.size());
        verify(transactionRepository).findAllByCustomerId("CUST000001", Pageable.unpaged());
    }

    @Test
    void getCustomerRecentTransactions_ShouldUseFetchedCustomerAndLimitToFive() {
        Customers principal = new Customers();
        principal.setUsername("john_doe");

        Customers persisted = new Customers();
        persisted.setCustomerId("CUST000001");
        persisted.setUsername("john_doe");

        Transaction tx = new Transaction();
        tx.setId("TX-1");

        when(customerRepository.findCustomerByUsername("john_doe")).thenReturn(persisted);
        when(transactionRepository.findAllByCustomerId(eq("CUST000001"), eq(Pageable.ofSize(5))))
                .thenReturn(List.of(tx));

        List<Transaction> result = transactionService.getCustomerRecentTransactions(principal);

        assertEquals(1, result.size());
        verify(transactionRepository).findAllByCustomerId("CUST000001", Pageable.ofSize(5));
    }

    @Test
    void getCustomerRecentTransactions_ShouldThrowException_WhenCustomerNotFound() {
        Customers principal = new Customers();
        principal.setUsername("unknown");
        when(customerRepository.findCustomerByUsername("unknown")).thenReturn(null);

        assertThrows(InvalidAuthenticationException.class,
                () -> transactionService.getCustomerRecentTransactions(principal));
        verify(transactionRepository, never()).findAllByCustomerId(anyString(), any());
    }

    @Test
    void getDailyWithdrawnAmount_ShouldQueryFullDayRangeAndFallbackToZero() {
        LocalDate date = LocalDate.of(2027, 1, 1);
        LocalDateTime start = LocalDateTime.of(2027, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2027, 1, 2, 0, 0);

        when(transactionRepository.sumOutgoingAmountByAccountAndDateRange("SAV-1", start, end))
                .thenReturn(new BigDecimal("140.50"));

        assertEquals(0, new BigDecimal("140.50")
                .compareTo(transactionService.getDailyWithdrawnAmount("SAV-1", date)));
        assertEquals(0, BigDecimal.ZERO.compareTo(transactionService.getDailyWithdrawnAmount(null, date)));
        assertEquals(0, BigDecimal.ZERO.compareTo(transactionService.getDailyWithdrawnAmount("SAV-1", null)));
    }
}
