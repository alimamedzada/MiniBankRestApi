package test;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.entity.CheckingAccount;
import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountServiceInter;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.repository.CustomerRepository;
import com.company.MiniBankByUsingSpring.customers.service.impl.CustomerServiceImpl;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.util.IdentifierUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AccountServiceInter accountService;

    @InjectMocks
    private CustomerServiceImpl customerService;

    @Test
    void addCustomer_ShouldGenerateIdAndAddAccountWithoutDuplicateSave() {
        Customers customer = new Customers();
        Accounts account = new CheckingAccount(BigDecimal.ZERO);

        try (MockedStatic<IdentifierUtil> mockedUtil = Mockito.mockStatic(IdentifierUtil.class)) {
            mockedUtil.when(() -> IdentifierUtil.generateId(10)).thenReturn("CUST000001");
            when(accountService.createAccount("CHECKING", BigDecimal.ZERO)).thenReturn(account);

            boolean result = customerService.addCustomer(customer, "CHECKING");

            assertTrue(result);
            assertEquals("CUST000001", customer.getCustomerId());
            verify(accountService).addAccountToCustomer(customer, account);
            verify(customerRepository, never()).save(customer);
        }
    }

    @Test
    void addCustomer_ShouldKeepExistingId_WhenAlreadySet() {
        Customers customer = new Customers();
        customer.setCustomerId("EXISTING01");
        Accounts account = new CheckingAccount(BigDecimal.ZERO);

        try (MockedStatic<IdentifierUtil> mockedUtil = Mockito.mockStatic(IdentifierUtil.class)) {
            when(accountService.createAccount("CHECKING", BigDecimal.ZERO)).thenReturn(account);

            boolean result = customerService.addCustomer(customer);

            assertTrue(result);
            assertEquals("EXISTING01", customer.getCustomerId());
            mockedUtil.verify(() -> IdentifierUtil.generateId(anyInt()), never());
            verify(accountService).addAccountToCustomer(customer, account);
        }
    }

    @Test
    void getCustomerById_ShouldReturnCustomer_WhenExists() {
        Customers customer = new Customers();
        customer.setCustomerId("CUST000001");
        when(customerRepository.findById("CUST000001")).thenReturn(Optional.of(customer));

        Customers result = customerService.getCustomerById("CUST000001");

        assertEquals("CUST000001", result.getCustomerId());
    }

    @Test
    void getCustomerById_ShouldThrowException_WhenNotFound() {
        when(customerRepository.findById("MISSING")).thenReturn(Optional.empty());

        assertThrows(InvalidAuthenticationException.class,
                () -> customerService.getCustomerById("MISSING"));
    }

    @Test
    void findCustomerByUsername_ShouldReturnCustomer() {
        Customers customer = new Customers();
        customer.setUsername("john_doe");
        when(customerRepository.findCustomerByUsername("john_doe")).thenReturn(customer);

        Customers result = customerService.findCustomerByUsername("john_doe");

        assertNotNull(result);
        assertEquals("john_doe", result.getUsername());
    }

    @Test
    void getTotalBalance_ShouldReturnAggregatedBalance_WhenCustomerExists() {
        String customerId = "CUST000001";
        when(customerRepository.existsById(customerId)).thenReturn(true);
        when(customerRepository.findTotalBalanceByCustomerId(customerId))
                .thenReturn(new BigDecimal("1250.50"));

        BigDecimal result = customerService.getTotalBalance(customerId);

        assertEquals(0, new BigDecimal("1250.50").compareTo(result));
    }

    @Test
    void getTotalBalance_ShouldThrowException_WhenCustomerDoesNotExist() {
        when(customerRepository.existsById("MISSING")).thenReturn(false);

        assertThrows(InvalidAuthenticationException.class,
                () -> customerService.getTotalBalance("MISSING"));

        verify(customerRepository, never()).findTotalBalanceByCustomerId(anyString());
    }

    @Test
    void changePassword_ShouldLookupByUsernameAndUpdatePassword() {
        Customers customer = new Customers();
        customer.setCustomerId("CUST000001");
        customer.setUsername("john_doe");
        customer.setPassword("old_encoded");
        customer.setHasLocalPassword(false);

        when(customerRepository.findCustomerByUsername("john_doe")).thenReturn(customer);

        boolean result = customerService.changePassword("john_doe", "new_encoded");

        assertTrue(result);
        assertEquals("new_encoded", customer.getPassword());
        assertTrue(customer.isHasLocalPassword());
        verify(customerRepository).findCustomerByUsername("john_doe");
        verify(customerRepository, never()).findById(anyString());
        verify(customerRepository).save(customer);
    }

    @Test
    void changePassword_ShouldThrowException_WhenUsernameNotFound() {
        when(customerRepository.findCustomerByUsername("unknown")).thenReturn(null);

        assertThrows(InvalidAuthenticationException.class,
                () -> customerService.changePassword("unknown", "new_encoded"));

        verify(customerRepository, never()).save(any());
    }

    @Test
    void deleteCustomerById_ShouldReturnTrue_WhenCustomerExists() {
        when(customerRepository.existsById("CUST000001")).thenReturn(true);

        boolean result = customerService.deleteCustomerById("CUST000001");

        assertTrue(result);
        verify(customerRepository).deleteById("CUST000001");
    }

    @Test
    void deleteCustomerById_ShouldReturnFalse_WhenCustomerDoesNotExist() {
        when(customerRepository.existsById("MISSING")).thenReturn(false);

        boolean result = customerService.deleteCustomerById("MISSING");

        assertFalse(result);
        verify(customerRepository, never()).deleteById(anyString());
    }
}
