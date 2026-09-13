package com.company.MiniBankWebAppByUsingRest.customer.controller;

import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountServiceInter;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomerResponseDTO;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.dto.ResponseDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.mapper.TransactionMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

@CrossOrigin(origins = "*")
@RestController
public class CustomersRestController {

    private final CustomerServiceInter cService;
    private final AccountServiceInter aService;
    private final CustomersMapper cMapper;
    private final TransactionServiceInter tService;
    private final TransactionMapper tMapper;

    public CustomersRestController(CustomerServiceInter cService, AccountServiceInter aService, TransactionMapper tMapper, CustomersMapper cMapper, TransactionServiceInter tService){
        this.aService = aService;
        this.tMapper=tMapper;
        this.cMapper= cMapper;
        this.cService=cService;
        this.tService=tService;
    }

    @GetMapping("/customer")
    public ResponseEntity<ResponseDTO> showCustomerPage(Principal principal) {

        CustomersDTO customer = cMapper.toDto(cService.findCustomerByUsername(principal.getName()));
        BigDecimal totalBalance = cService.getTotalBalance(customer.getCustomerId());

        List<TransactionDTO> transactions = tMapper.toDtoList(tService.getRecentTransactionsByCustomerId(customer.getCustomerId(), 2));

        List<String> myAccountIds = aService.getAccountIds(cMapper.toEntity(customer));

        for (TransactionDTO tDto : transactions) {
            boolean isFromMe = myAccountIds.contains(tDto.getFromAccountId());
            boolean isToMe = myAccountIds.contains(tDto.getToIban());

            if (isFromMe && isToMe) {
                tDto.setTransactionType("INTERNAL");
            } else if (isFromMe) {
                tDto.setTransactionType("OUTGOING");
            } else {
                tDto.setTransactionType("INCOMING");
            }
        }
        CustomerResponseDTO crDto = new CustomerResponseDTO();
        crDto.setCustomer(customer);
        crDto.setTotalBalance(totalBalance);
        crDto.setTransactions(transactions);

        return ResponseEntity.ok(ResponseDTO.of(crDto));
    }
}
