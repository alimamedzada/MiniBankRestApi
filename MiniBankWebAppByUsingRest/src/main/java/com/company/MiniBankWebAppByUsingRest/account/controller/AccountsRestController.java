package com.company.MiniBankWebAppByUsingRest.account.controller;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountServiceInter;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankWebAppByUsingRest.account.dto.*;
import com.company.MiniBankWebAppByUsingRest.account.mapper.AccountsMapper;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

@CrossOrigin(origins = "*")
@RestController
public class AccountsRestController {

    private final CustomerServiceInter cService;
    private final AccountsMapper aMapper;
    private final CustomersMapper cMapper;
    private final AccountServiceInter aService;

    public AccountsRestController(CustomerServiceInter cService, AccountsMapper aMapper, CustomersMapper cMapper, AccountServiceInter aService) {
        this.aMapper = aMapper;
        this.cMapper = cMapper;
        this.cService = cService;
        this.aService = aService;
    }

    @GetMapping("/accounts")
    public ResponseEntity<ResponseDTO> getAccountsPage(Principal principal) {
        CustomersDTO customer = cMapper.toDto(
                cService.findCustomerByUsername(principal.getName()));

        BigDecimal totalBalance = cService.getTotalBalance(
                customer.getCustomerId());
        List<AccountsDTO> list = customer.getAccounts();
        AccountsResponseDTO asDto = new AccountsResponseDTO();

        asDto.setAccounts(list);
        asDto.setTotalBalance(totalBalance);

        return ResponseEntity.ok(ResponseDTO.of(asDto));
    }

    @GetMapping("/accounts/{id}")
    public ResponseEntity<ResponseDTO> getAccountDetails(
            @PathVariable @NotBlank(message = "ID boş olamaz!") String id) {

        AccountsDTO account = aMapper.toDto(aService.findAccountById(id));

        return ResponseEntity.ok(ResponseDTO.of(account));
    }

    @PostMapping("/create-new-account")
    public ResponseEntity<ResponseDTO> openAccount(
            @Valid @RequestBody CreateAccountDTO cadto, Principal principal) {

        Customers customer = (cService.findCustomerByUsername(
                principal.getName()));

        Accounts acc = aService.createAccount(
                cadto.getAccountType(), cadto.getBalance());

        aService.addAccountToCustomer(customer, acc);
        return ResponseEntity.ok(ResponseDTO.of(
                null, "New Account has been successfully created!"));
    }
}
