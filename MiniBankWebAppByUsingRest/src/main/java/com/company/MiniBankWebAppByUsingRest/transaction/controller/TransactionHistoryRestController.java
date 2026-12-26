package com.company.MiniBankWebAppByUsingRest.transaction.controller;

import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.ResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionHistoryResponseDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.mapper.TransactionMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@RestController
public class TransactionHistoryRestController {

    private final CustomerServiceInter cService;
    private final CustomersMapper cMapper;
    private final TransactionMapper tMapper;
    private final TransactionServiceInter tService;

    public TransactionHistoryRestController(CustomerServiceInter cService,
                                            CustomersMapper cMapper,
                                            TransactionMapper tMapper,
                                            TransactionServiceInter tService) {
        this.cMapper = cMapper;
        this.cService = cService;
        this.tMapper = tMapper;
        this.tService = tService;
    }

    @GetMapping("/transaction-history")
    public ResponseEntity<ResponseDTO> showTransactionHistoryPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String type,
            Principal principal
    ) {
        if (principal == null) {
            throw new InvalidAuthenticationException("Authenticated user not found!");
        }

        Customers customerEntity = cService.findCustomerByUsername(principal.getName());
        if (customerEntity == null) {
            throw new InvalidAuthenticationException("Customer not found!");
        }

        CustomersDTO customer = cMapper.toDto(customerEntity);
        List<TransactionDTO> listT = tMapper.toDtoList(
                tService.getTransactionsByCustomerId(customerEntity.getCustomerId()));

        for (TransactionDTO tDto : listT) {
            tDto.setTransactionType(
                    tService.resolveTransactionType(
                            tDto.getFromAccountId(),
                            tDto.getToIban(),
                            customerEntity.getAccounts()
                    )
            );
        }

        List<TransactionDTO> filteredList = new ArrayList<>();
        for (TransactionDTO t : listT) {
            boolean matchKeyword = true;
            boolean matchType = true;
            boolean matchDate = true;
            if (keyword != null && !keyword.trim().isEmpty()) {
                String lowerKeyword = keyword.trim().toLowerCase();
                boolean inDesc = t.getDescription() != null && t.getDescription().toLowerCase().contains(lowerKeyword);
                boolean inIban = t.getToIban() != null && t.getToIban().toLowerCase().contains(lowerKeyword);
                if (!inDesc && !inIban) {
                    matchKeyword = false;
                }
            }
            if (type != null && !type.trim().isEmpty() && !"ALL".equalsIgnoreCase(type.trim())) {
                if (t.getTransactionType() == null || !t.getTransactionType().equalsIgnoreCase(type.trim())) {
                    matchType = false;
                }
            }
            if (date != null && !date.trim().isEmpty()) {
                if (t.getTransactionDate() == null || !t.getTransactionDate().toLocalDate().toString().equals(date.trim())) {
                    matchDate = false;
                }
            }
            if (matchDate && matchType && matchKeyword) {
                filteredList.add(t);
            }
        }

        TransactionHistoryResponseDTO thDto = new TransactionHistoryResponseDTO();
        thDto.setCustomer(customer);
        thDto.setFilteredList(filteredList);

        return ResponseEntity.ok(ResponseDTO.of(thDto));
    }
}
