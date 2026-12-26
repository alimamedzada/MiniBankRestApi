package com.company.MiniBankWebAppByUsingRest.transaction.controller;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.entity.CheckingAccount;
import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountServiceInter;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.MoneyTransferResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.QuickTransferDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.ResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.mapper.TransactionMapper;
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
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MoneyTransferRestControllerTest {

    @Mock
    private AccountServiceInter accountService;

    @Mock
    private CustomerServiceInter customerService;

    @Mock
    private TransactionMapper transactionMapper;

    @Mock
    private CustomersMapper customersMapper;

    @Mock
    private TransactionServiceInter transactionService;

    @InjectMocks
    private MoneyTransferRestController moneyTransferRestController;

    @Test
    void showMoneyTransferPage_ShouldLoadRecipientsInSingleBatchQuery() {
        Customers sender = new Customers();
        sender.setCustomerId("CUST-1");
        sender.setUsername("john_doe");

        CustomersDTO senderDto = new CustomersDTO();
        senderDto.setCustomerId("CUST-1");
        senderDto.setUsername("john_doe");

        Customers recipient1 = new Customers("Ali", "Aliyev", 28, "AZE111");
        Accounts recipientAcc1 = new CheckingAccount(BigDecimal.TEN);
        recipientAcc1.setId("IBAN_R1");
        recipientAcc1.setCustomer(recipient1);

        Transaction tx1 = new Transaction();
        Transaction tx2 = new Transaction();

        TransactionDTO txDto1 = new TransactionDTO();
        txDto1.setToIban("IBAN_R1");
        TransactionDTO txDto2 = new TransactionDTO();
        txDto2.setToIban("IBAN_EXTERNAL");

        Principal principal = () -> "john_doe";

        when(customerService.findCustomerByUsername("john_doe")).thenReturn(sender);
        when(customersMapper.toDto(sender)).thenReturn(senderDto);
        when(transactionService.getTransactionsByCustomerId("CUST-1")).thenReturn(List.of(tx1, tx2));
        when(transactionMapper.toDtoList(List.of(tx1, tx2))).thenReturn(List.of(txDto1, txDto2));
        when(accountService.findAccountsWithCustomerByIds(Set.of("IBAN_R1", "IBAN_EXTERNAL")))
                .thenReturn(List.of(recipientAcc1));

        ResponseEntity<ResponseDTO> response = moneyTransferRestController.showMoneyTransferPage(principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        MoneyTransferResponseDTO body = (MoneyTransferResponseDTO) response.getBody().getObj();
        assertEquals("Ali", body.getTransactionList().get(0).getRecipientName());
        assertEquals("Aliyev", body.getTransactionList().get(0).getRecipientSurname());
        assertNull(body.getTransactionList().get(1).getRecipientName());

        verify(accountService, times(1)).findAccountsWithCustomerByIds(Set.of("IBAN_R1", "IBAN_EXTERNAL"));
        verify(accountService, never()).findAccountById(anyString());
        verify(customerService, never()).getCustomerById(anyString());
    }

    @Test
    void transferMoney_ShouldTransfer_WhenUserOwnsSourceAccount() {
        Customers owner = new Customers();
        owner.setUsername("john_doe");

        Accounts fromAcc = new CheckingAccount(new BigDecimal("500.00"));
        fromAcc.setId("IBAN_FROM");
        fromAcc.setCustomer(owner);

        TransactionDTO dto = new TransactionDTO();
        dto.setFromAccountId("IBAN_FROM");
        dto.setToIban("IBAN_TO");
        dto.setAmount(new BigDecimal("50.00"));
        dto.setDescription("Lunch");

        Principal principal = () -> "john_doe";
        when(accountService.findAccountById("IBAN_FROM")).thenReturn(fromAcc);

        ResponseEntity<ResponseDTO> response = moneyTransferRestController.transferMoney(dto, principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(accountService).transfer("IBAN_FROM", "IBAN_TO", new BigDecimal("50.00"), "Lunch");
    }

    @Test
    void transferMoney_ShouldThrowAccessDeniedException_WhenUserDoesNotOwnSourceAccount() {
        Customers owner = new Customers();
        owner.setUsername("john_doe");

        Accounts fromAcc = new CheckingAccount(new BigDecimal("500.00"));
        fromAcc.setId("IBAN_FROM");
        fromAcc.setCustomer(owner);

        TransactionDTO dto = new TransactionDTO();
        dto.setFromAccountId("IBAN_FROM");
        dto.setToIban("IBAN_TO");
        dto.setAmount(new BigDecimal("50.00"));

        Principal attacker = () -> "attacker";
        when(accountService.findAccountById("IBAN_FROM")).thenReturn(fromAcc);

        assertThrows(AccessDeniedException.class,
                () -> moneyTransferRestController.transferMoney(dto, attacker));

        verify(accountService, never()).transfer(any(), any(), any(), any());
    }

    @Test
    void quickTransferMoney_ShouldOverrideCustomerIdFromPrincipal() {
        Customers customer = new Customers();
        customer.setCustomerId("CUST-REAL");
        customer.setUsername("john_doe");

        QuickTransferDTO dto = new QuickTransferDTO();
        dto.setCustomerId("CUST-SPOOFED");
        dto.setToIban("IBAN_TO");
        dto.setAmount(new BigDecimal("25.00"));

        Principal principal = () -> "john_doe";
        when(customerService.findCustomerByUsername("john_doe")).thenReturn(customer);

        ResponseEntity<ResponseDTO> response = moneyTransferRestController.quickTransferMoney(dto, principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("CUST-REAL", dto.getCustomerId());
        verify(accountService).quickTransfer("CUST-REAL", "IBAN_TO", new BigDecimal("25.00"));
    }
}
