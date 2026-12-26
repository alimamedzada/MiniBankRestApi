package com.company.MiniBankWebAppByUsingRest.transaction.service.impl;

import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionHistoryResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.mapper.TransactionMapper;
import com.company.MiniBankWebAppByUsingRest.transaction.service.inter.TransactionHistoryQueryServiceInter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class TransactionHistoryQueryServiceImpl implements TransactionHistoryQueryServiceInter {

    private final CustomerServiceInter cService;
    private final CustomersMapper cMapper;
    private final TransactionMapper tMapper;
    private final TransactionServiceInter tService;

    public TransactionHistoryQueryServiceImpl(CustomerServiceInter cService,
                                              CustomersMapper cMapper,
                                              TransactionMapper tMapper,
                                              TransactionServiceInter tService) {
        this.cService = cService;
        this.cMapper = cMapper;
        this.tMapper = tMapper;
        this.tService = tService;
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionHistoryResponseDTO getFilteredHistory(
            String username,
            String keyword,
            String date,
            String type) {
        if (username == null || username.isBlank()) {
            throw new InvalidAuthenticationException("Authenticated user not found!");
        }

        Customers customerEntity = cService.findCustomerByUsername(username);
        if (customerEntity == null) {
            throw new InvalidAuthenticationException("Customer not found!");
        }

        CustomersDTO customer = cMapper.toDto(customerEntity);
        List<TransactionDTO> allTransactions = tMapper.toDtoList(
                tService.getTransactionsByCustomerId(customerEntity.getCustomerId()));

        for (TransactionDTO tDto : allTransactions) {
            tDto.setTransactionType(
                    tService.resolveTransactionType(
                            tDto.getFromAccountId(),
                            tDto.getToIban(),
                            customerEntity.getAccounts()
                    )
            );
        }

        List<TransactionDTO> filteredList = applyFilters(allTransactions, keyword, date, type);

        TransactionHistoryResponseDTO response = new TransactionHistoryResponseDTO();
        response.setCustomer(customer);
        response.setFilteredList(filteredList);
        return response;
    }

    private List<TransactionDTO> applyFilters(
            List<TransactionDTO> transactions,
            String keyword,
            String date,
            String type) {
        List<TransactionDTO> filtered = new ArrayList<>();
        String normalizedKeyword = (keyword != null && !keyword.trim().isEmpty())
                ? keyword.trim().toLowerCase()
                : null;
        String normalizedType = (type != null && !type.trim().isEmpty() && !"ALL".equalsIgnoreCase(type.trim()))
                ? type.trim()
                : null;
        String normalizedDate = (date != null && !date.trim().isEmpty())
                ? date.trim()
                : null;

        for (TransactionDTO t : transactions) {
            if (normalizedKeyword != null) {
                boolean inDesc = t.getDescription() != null
                        && t.getDescription().toLowerCase().contains(normalizedKeyword);
                boolean inIban = t.getToIban() != null
                        && t.getToIban().toLowerCase().contains(normalizedKeyword);
                if (!inDesc && !inIban) {
                    continue;
                }
            }
            if (normalizedType != null) {
                if (t.getTransactionType() == null
                        || !t.getTransactionType().equalsIgnoreCase(normalizedType)) {
                    continue;
                }
            }
            if (normalizedDate != null) {
                if (t.getTransactionDate() == null
                        || !t.getTransactionDate().toLocalDate().toString().equals(normalizedDate)) {
                    continue;
                }
            }
            filtered.add(t);
        }
        return filtered;
    }
}
