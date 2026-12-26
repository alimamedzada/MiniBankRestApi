package com.company.MiniBankWebAppByUsingRest.transaction.controller;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.entity.CheckingAccount;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.ResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionHistoryResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.mapper.TransactionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionHistoryRestControllerTest {

    @Mock
    private CustomerServiceInter customerService;

    @Mock
    private CustomersMapper customersMapper;

    @Mock
    private TransactionMapper transactionMapper;

    @Mock
    private TransactionServiceInter transactionService;

    @InjectMocks
    private TransactionHistoryRestController transactionHistoryRestController;

    @Test
    void showTransactionHistoryPage_ShouldFilterByKeywordDateAndCaseInsensitiveType() {
        Accounts myAcc = new CheckingAccount(new BigDecimal("500.00"));
        myAcc.setId("MY_IBAN");

        Customers customerEntity = new Customers();
        customerEntity.setCustomerId("CUST-1");
        customerEntity.setUsername("john_doe");
        customerEntity.setAccounts(List.of(myAcc));

        CustomersDTO customerDto = new CustomersDTO();
        customerDto.setCustomerId("CUST-1");

        Transaction tx1 = new Transaction();
        Transaction tx2 = new Transaction();

        TransactionDTO dto1 = new TransactionDTO();
        dto1.setFromAccountId("MY_IBAN");
        dto1.setToIban("OTHER_IBAN");
        dto1.setDescription("Coffee shop");
        dto1.setTransactionDate(LocalDateTime.of(2026, 5, 10, 12, 30));

        TransactionDTO dto2 = new TransactionDTO();
        dto2.setFromAccountId("OTHER_IBAN");
        dto2.setToIban("MY_IBAN");
        dto2.setDescription("Salary");
        dto2.setTransactionDate(LocalDateTime.of(2026, 5, 11, 9, 0));

        Principal principal = () -> "john_doe";

        when(customerService.findCustomerByUsername("john_doe")).thenReturn(customerEntity);
        when(customersMapper.toDto(customerEntity)).thenReturn(customerDto);
        when(transactionService.getTransactionsByCustomerId("CUST-1")).thenReturn(List.of(tx1, tx2));
        when(transactionMapper.toDtoList(List.of(tx1, tx2))).thenReturn(List.of(dto1, dto2));
        when(transactionService.resolveTransactionType("MY_IBAN", "OTHER_IBAN", customerEntity.getAccounts()))
                .thenReturn("OUTGOING");
        when(transactionService.resolveTransactionType("OTHER_IBAN", "MY_IBAN", customerEntity.getAccounts()))
                .thenReturn("INCOMING");

        ResponseEntity<ResponseDTO> response = transactionHistoryRestController.showTransactionHistoryPage(
                "coffee", "2026-05-10", "outgoing", principal);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        TransactionHistoryResponseDTO body = (TransactionHistoryResponseDTO) response.getBody().getObj();
        assertEquals(1, body.getFilteredList().size());
        assertEquals("Coffee shop", body.getFilteredList().get(0).getDescription());
        assertEquals("OUTGOING", body.getFilteredList().get(0).getTransactionType());
    }

    @Test
    void showTransactionHistoryPage_ShouldThrowException_WhenCustomerNotFound() {
        Principal principal = () -> "unknown";
        when(customerService.findCustomerByUsername("unknown")).thenReturn(null);

        assertThrows(InvalidAuthenticationException.class,
                () -> transactionHistoryRestController.showTransactionHistoryPage(null, null, null, principal));
    }
}
