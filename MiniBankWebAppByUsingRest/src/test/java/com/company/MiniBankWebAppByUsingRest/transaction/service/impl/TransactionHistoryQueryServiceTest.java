package com.company.MiniBankWebAppByUsingRest.transaction.service.impl;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.entity.CheckingAccount;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionHistoryResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.mapper.TransactionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionHistoryQueryServiceTest {

    @Mock
    private CustomerServiceInter customerService;

    @Mock
    private CustomersMapper customersMapper;

    @Mock
    private TransactionMapper transactionMapper;

    @Mock
    private TransactionServiceInter transactionService;

    @InjectMocks
    private TransactionHistoryQueryServiceImpl queryService;

    @Test
    void getFilteredHistory_ShouldFilterByKeywordDateAndCaseInsensitiveType() {
        Accounts myAcc = new CheckingAccount(new BigDecimal("500.00"));
        myAcc.setId("MY_IBAN");

        Customers customerEntity = new Customers();
        customerEntity.setCustomerId("CUST-1");
        customerEntity.setUsername("john_doe");
        customerEntity.setAccounts(List.of(myAcc));

        CustomersDTO customerDto = new CustomersDTO();
        customerDto.setCustomerId("CUST-1");
        customerDto.setUsername("john_doe");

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

        when(customerService.findCustomerByUsername("john_doe")).thenReturn(customerEntity);
        when(customersMapper.toDto(customerEntity)).thenReturn(customerDto);
        when(transactionService.getTransactionsByCustomerId("CUST-1")).thenReturn(List.of(tx1, tx2));
        when(transactionMapper.toDtoList(List.of(tx1, tx2))).thenReturn(List.of(dto1, dto2));
        when(transactionService.resolveTransactionType("MY_IBAN", "OTHER_IBAN", customerEntity.getAccounts()))
                .thenReturn("OUTGOING");
        when(transactionService.resolveTransactionType("OTHER_IBAN", "MY_IBAN", customerEntity.getAccounts()))
                .thenReturn("INCOMING");

        TransactionHistoryResponseDTO result = queryService.getFilteredHistory(
                "john_doe", "coffee", "2026-05-10", "outgoing");

        assertEquals(customerDto, result.getCustomer());
        assertEquals(1, result.getFilteredList().size());
        assertEquals("Coffee shop", result.getFilteredList().get(0).getDescription());
        assertEquals("OUTGOING", result.getFilteredList().get(0).getTransactionType());
    }

    @Test
    void getFilteredHistory_ShouldThrowException_WhenUserNotFoundOrBlank() {
        when(customerService.findCustomerByUsername("unknown")).thenReturn(null);

        assertThrows(InvalidAuthenticationException.class,
                () -> queryService.getFilteredHistory("unknown", null, null, null));
        assertThrows(InvalidAuthenticationException.class,
                () -> queryService.getFilteredHistory("  ", null, null, null));
    }
}
