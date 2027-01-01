package com.company.MiniBankWebAppByUsingRest.account.controller;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.entity.CheckingAccount;
import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountServiceInter;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankWebAppByUsingRest.account.dto.AccountsDTO;
import com.company.MiniBankWebAppByUsingRest.account.dto.CreateAccountDTO;
import com.company.MiniBankWebAppByUsingRest.account.mapper.AccountsMapper;
import com.company.MiniBankWebAppByUsingRest.common.dto.ApiResponse;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.security.Principal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountsRestControllerTest {

    @Mock
    private CustomerServiceInter customerService;

    @Mock
    private AccountsMapper accountsMapper;

    @Mock
    private CustomersMapper customersMapper;

    @Mock
    private AccountServiceInter accountService;

    @InjectMocks
    private AccountsRestController accountsRestController;

    @Test
    void getAccountDetails_ShouldReturnAccount_WhenUserIsOwner() {
        String accountId = "AZ21NABZ00000000137010001944";
        Customers owner = new Customers();
        owner.setUsername("john_doe");

        Accounts account = new CheckingAccount(new BigDecimal("250.00"));
        account.setId(accountId);
        account.setCustomer(owner);

        AccountsDTO expectedDto = new AccountsDTO();
        expectedDto.setId(accountId);
        expectedDto.setCustomerUsername("john_doe");
        expectedDto.setBalance(new BigDecimal("250.00"));

        Principal principal = () -> "john_doe";

        when(accountService.findAccountById(accountId)).thenReturn(account);
        when(accountsMapper.toDto(account)).thenReturn(expectedDto);

        ResponseEntity<ApiResponse<AccountsDTO>> response = accountsRestController.getAccountDetails(accountId, principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(expectedDto, response.getBody().getObj());
        verify(accountsMapper).toDto(account);
    }

    @Test
    void getAccountDetails_ShouldThrowAccessDeniedException_WhenUserIsNotOwner() {
        String accountId = "AZ21NABZ00000000137010001944";
        Customers owner = new Customers();
        owner.setUsername("john_doe");

        Accounts account = new CheckingAccount(new BigDecimal("250.00"));
        account.setId(accountId);
        account.setCustomer(owner);

        Principal attackerPrincipal = () -> "other_user";

        when(accountService.findAccountById(accountId)).thenReturn(account);

        assertThrows(AccessDeniedException.class,
                () -> accountsRestController.getAccountDetails(accountId, attackerPrincipal));

        verify(accountsMapper, never()).toDto(any());
    }

    @Test
    void getAccountDetails_ShouldThrowAccessDeniedException_WhenAccountHasNoOwner() {
        String accountId = "AZ21NABZ00000000137010001944";
        Accounts account = new CheckingAccount(new BigDecimal("100.00"));
        account.setId(accountId);
        account.setCustomer(null);

        Principal principal = () -> "john_doe";

        when(accountService.findAccountById(accountId)).thenReturn(account);

        assertThrows(AccessDeniedException.class,
                () -> accountsRestController.getAccountDetails(accountId, principal));

        verify(accountsMapper, never()).toDto(any());
    }

    @Test
    void openAccount_ShouldDelegateToService_WhenZeroBalance() {
        Customers customer = new Customers();
        customer.setCustomerId("CUST-1");
        customer.setUsername("john_doe");

        CreateAccountDTO dto = new CreateAccountDTO();
        dto.setAccountType("SAVINGS");
        dto.setBalance(BigDecimal.ZERO);

        Principal principal = () -> "john_doe";
        when(customerService.findCustomerByUsername("john_doe")).thenReturn(customer);

        ResponseEntity<ApiResponse<Void>> response = accountsRestController.openAccount(dto, principal);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        verify(accountService).openAccountForCustomer(customer, "SAVINGS", BigDecimal.ZERO, null);
    }

    @Test
    void openAccount_ShouldThrowAccessDeniedException_WhenSourceAccountBelongsToAnotherUser() {
        Customers authenticatedUser = new Customers();
        authenticatedUser.setCustomerId("CUST-1");
        authenticatedUser.setUsername("john_doe");

        Customers victim = new Customers();
        victim.setCustomerId("CUST-2");
        victim.setUsername("victim_user");

        Accounts victimAccount = new CheckingAccount(new BigDecimal("1000.00"));
        victimAccount.setId("VICTIM_IBAN");
        victimAccount.setCustomer(victim);

        CreateAccountDTO dto = new CreateAccountDTO();
        dto.setAccountType("CHECKING");
        dto.setBalance(new BigDecimal("200.00"));
        dto.setSourceAccountId("VICTIM_IBAN");

        Principal principal = () -> "john_doe";
        when(customerService.findCustomerByUsername("john_doe")).thenReturn(authenticatedUser);
        when(accountService.findAccountById("VICTIM_IBAN")).thenReturn(victimAccount);

        assertThrows(AccessDeniedException.class,
                () -> accountsRestController.openAccount(dto, principal));

        verify(accountService, never()).openAccountForCustomer(any(), any(), any(), any());
    }
}
