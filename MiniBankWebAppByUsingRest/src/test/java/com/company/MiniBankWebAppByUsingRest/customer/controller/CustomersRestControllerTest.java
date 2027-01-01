package com.company.MiniBankWebAppByUsingRest.customer.controller;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.entity.CheckingAccount;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import com.company.MiniBankWebAppByUsingRest.common.dto.ApiResponse;
import com.company.MiniBankWebAppByUsingRest.customer.dto.ChangePasswordDTO;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomerResponseDTO;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.mapper.TransactionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomersRestControllerTest {

    @Mock
    private CustomerServiceInter customerService;

    @Mock
    private TransactionMapper transactionMapper;

    @Mock
    private CustomersMapper customersMapper;

    @Mock
    private TransactionServiceInter transactionService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private CustomersRestController customersRestController;

    @Test
    void showCustomerPage_ShouldResolveTransactionTypesUsingCustomerAccounts() {
        String customerId = "CUST000001";
        String myIban = "AZ21NABZ00000000137010001944";
        String otherIban = "AZ21NABZ00000000137010009999";

        Accounts myAccount = new CheckingAccount(new BigDecimal("500.00"));
        myAccount.setId(myIban);

        Customers customerEntity = new Customers();
        customerEntity.setCustomerId(customerId);
        customerEntity.setUsername("john_doe");
        customerEntity.setAccounts(List.of(myAccount));

        CustomersDTO customerDto = new CustomersDTO();
        customerDto.setCustomerId(customerId);
        customerDto.setUsername("john_doe");

        Transaction outgoingEntity = new Transaction();
        Transaction incomingEntity = new Transaction();
        List<Transaction> recentEntities = List.of(outgoingEntity, incomingEntity);

        TransactionDTO outgoingDto = new TransactionDTO();
        outgoingDto.setFromAccountId(myIban);
        outgoingDto.setToIban(otherIban);

        TransactionDTO incomingDto = new TransactionDTO();
        incomingDto.setFromAccountId(otherIban);
        incomingDto.setToIban(myIban);

        Principal principal = () -> "john_doe";

        when(customerService.findCustomerByUsername("john_doe")).thenReturn(customerEntity);
        when(customersMapper.toDto(customerEntity)).thenReturn(customerDto);
        when(customerService.getTotalBalance(customerId)).thenReturn(new BigDecimal("500.00"));
        when(transactionService.getRecentTransactionsByCustomerId(customerId, 2)).thenReturn(recentEntities);
        when(transactionMapper.toDtoList(recentEntities)).thenReturn(List.of(outgoingDto, incomingDto));
        when(transactionService.resolveTransactionType(myIban, otherIban, customerEntity.getAccounts()))
                .thenReturn("OUTGOING");
        when(transactionService.resolveTransactionType(otherIban, myIban, customerEntity.getAccounts()))
                .thenReturn("INCOMING");

        ResponseEntity<ApiResponse<CustomerResponseDTO>> response = customersRestController.showCustomerPage(principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        CustomerResponseDTO body = response.getBody().getObj();
        assertEquals(customerDto, body.getCustomer());
        assertEquals(0, new BigDecimal("500.00").compareTo(body.getTotalBalance()));
        assertEquals("OUTGOING", body.getTransactions().get(0).getTransactionType());
        assertEquals("INCOMING", body.getTransactions().get(1).getTransactionType());
        verify(customersMapper, never()).toEntity(any());
    }

    @Test
    void showCustomerPage_ShouldThrowException_WhenCustomerNotFound() {
        Principal principal = () -> "ghost_user";
        when(customerService.findCustomerByUsername("ghost_user")).thenReturn(null);

        assertThrows(InvalidAuthenticationException.class,
                () -> customersRestController.showCustomerPage(principal));
    }

    @Test
    void showCustomerPage_ShouldThrowException_WhenPrincipalIsNull() {
        assertThrows(InvalidAuthenticationException.class,
                () -> customersRestController.showCustomerPage(null));

        verifyNoInteractions(customerService);
    }

    @Test
    void changePassword_ShouldUpdatePassword_WhenOldPasswordMatches() {
        Customers customer = new Customers();
        customer.setUsername("john_doe");
        customer.setPassword("$2a$10$oldHash");

        ChangePasswordDTO dto = new ChangePasswordDTO();
        dto.setOldPassword("oldSecret123");
        dto.setNewPassword("newSecret456");

        Principal principal = () -> "john_doe";
        when(customerService.findCustomerByUsername("john_doe")).thenReturn(customer);
        when(passwordEncoder.matches("oldSecret123", "$2a$10$oldHash")).thenReturn(true);
        when(passwordEncoder.matches("newSecret456", "$2a$10$oldHash")).thenReturn(false);
        when(passwordEncoder.encode("newSecret456")).thenReturn("$2a$10$newHash");

        ResponseEntity<ApiResponse<Void>> response = customersRestController.changePassword(dto, principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Password changed successfully!", response.getBody().getSuccessMessage());
        verify(customerService).changePassword("john_doe", "$2a$10$newHash");
    }

    @Test
    void changePassword_ShouldThrowUnauthorized_WhenOldPasswordIncorrect() {
        Customers customer = new Customers();
        customer.setUsername("john_doe");
        customer.setPassword("$2a$10$oldHash");

        ChangePasswordDTO dto = new ChangePasswordDTO();
        dto.setOldPassword("wrongOld");
        dto.setNewPassword("newSecret456");

        Principal principal = () -> "john_doe";
        when(customerService.findCustomerByUsername("john_doe")).thenReturn(customer);
        when(passwordEncoder.matches("wrongOld", "$2a$10$oldHash")).thenReturn(false);

        InvalidAuthenticationException ex = assertThrows(InvalidAuthenticationException.class,
                () -> customersRestController.changePassword(dto, principal));

        assertEquals("Current password is incorrect.", ex.getMessage());
        verify(customerService, never()).changePassword(anyString(), anyString());
    }

    @Test
    void changePassword_ShouldThrowBadRequest_WhenNewPasswordSameAsOld() {
        Customers customer = new Customers();
        customer.setUsername("john_doe");
        customer.setPassword("$2a$10$oldHash");

        ChangePasswordDTO dto = new ChangePasswordDTO();
        dto.setOldPassword("sameSecret123");
        dto.setNewPassword("sameSecret123");

        Principal principal = () -> "john_doe";
        when(customerService.findCustomerByUsername("john_doe")).thenReturn(customer);
        when(passwordEncoder.matches("sameSecret123", "$2a$10$oldHash")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> customersRestController.changePassword(dto, principal));

        verify(customerService, never()).changePassword(anyString(), anyString());
    }

    @Test
    void changePassword_ShouldSetPasswordWithoutOldPassword_WhenUserHasNoLocalPassword() {
        Customers customer = new Customers();
        customer.setUsername("google.user@gmail.com");
        customer.setPassword("$2a$10$randomOAuthHash");
        customer.setHasLocalPassword(false);

        ChangePasswordDTO dto = new ChangePasswordDTO();
        dto.setOldPassword(null);
        dto.setNewPassword("newSecret456");

        Principal principal = () -> "google.user@gmail.com";
        when(customerService.findCustomerByUsername("google.user@gmail.com")).thenReturn(customer);
        when(passwordEncoder.encode("newSecret456")).thenReturn("$2a$10$newHash");

        ResponseEntity<ApiResponse<Void>> response = customersRestController.changePassword(dto, principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Password set successfully! You can now also sign in with your email and password.",
                response.getBody().getSuccessMessage());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(customerService).changePassword("google.user@gmail.com", "$2a$10$newHash");
    }

    @Test
    void changePassword_ShouldThrowBadRequest_WhenLocalUserOmitsOldPassword() {
        Customers customer = new Customers();
        customer.setUsername("john_doe");
        customer.setPassword("$2a$10$oldHash");
        customer.setHasLocalPassword(true);

        ChangePasswordDTO dto = new ChangePasswordDTO();
        dto.setOldPassword("   ");
        dto.setNewPassword("newSecret456");

        Principal principal = () -> "john_doe";
        when(customerService.findCustomerByUsername("john_doe")).thenReturn(customer);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> customersRestController.changePassword(dto, principal));

        assertEquals("Current password is required.", ex.getMessage());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(customerService, never()).changePassword(anyString(), anyString());
    }
}
