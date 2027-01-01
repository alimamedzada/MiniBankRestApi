package com.company.MiniBankWebAppByUsingRest.account.controller;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import com.company.MiniBankByUsingSpring.accounts.service.inter.AccountServiceInter;
import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankWebAppByUsingRest.account.dto.AccountsDTO;
import com.company.MiniBankWebAppByUsingRest.account.dto.AccountsResponseDTO;
import com.company.MiniBankWebAppByUsingRest.account.dto.CreateAccountDTO;
import com.company.MiniBankWebAppByUsingRest.account.mapper.AccountsMapper;
import com.company.MiniBankWebAppByUsingRest.common.dto.ApiResponse;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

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
    public ResponseEntity<ApiResponse<AccountsResponseDTO>> getAccountsPage(Principal principal) {
        Customers customerEntity = getAuthenticatedCustomer(principal);
        CustomersDTO customer = cMapper.toDto(customerEntity);

        BigDecimal totalBalance = cService.getTotalBalance(customerEntity.getCustomerId());
        List<AccountsDTO> list = customer.getAccounts();
        AccountsResponseDTO asDto = new AccountsResponseDTO();

        asDto.setAccounts(list);
        asDto.setTotalBalance(totalBalance);

        return ResponseEntity.ok(ApiResponse.of(asDto));
    }

    @GetMapping("/accounts/{id}")
    public ResponseEntity<ApiResponse<AccountsDTO>> getAccountDetails(
            @PathVariable @NotBlank(message = "Account ID cannot be blank!") String id,
            Principal principal) {

        Accounts account = aService.findAccountById(id);

        if (principal == null
                || account.getCustomer() == null
                || !principal.getName().equals(account.getCustomer().getUsername())) {
            throw new AccessDeniedException("You do not have permission to access this account.");
        }

        AccountsDTO accountDto = aMapper.toDto(account);

        return ResponseEntity.ok(ApiResponse.of(accountDto));
    }

    @PostMapping("/create-new-account")
    public ResponseEntity<ApiResponse<Void>> openAccount(
            @Valid @RequestBody CreateAccountDTO cadto, Principal principal) {
        Customers customer = getAuthenticatedCustomer(principal);

        if (cadto.getBalance() != null
                && cadto.getBalance().compareTo(BigDecimal.ZERO) > 0
                && cadto.getSourceAccountId() != null
                && !cadto.getSourceAccountId().isBlank()) {
            Accounts sourceAccount = aService.findAccountById(cadto.getSourceAccountId().trim());
            if (sourceAccount.getCustomer() == null
                    || !principal.getName().equals(sourceAccount.getCustomer().getUsername())) {
                throw new AccessDeniedException("You do not have permission to transfer from this account.");
            }
        }

        aService.openAccountForCustomer(
                customer,
                cadto.getAccountType(),
                cadto.getBalance(),
                cadto.getSourceAccountId()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of(null, "New Account has been successfully created!"));
    }

    private Customers getAuthenticatedCustomer(Principal principal) {
        if (principal == null) {
            throw new InvalidAuthenticationException("Authenticated user not found!");
        }
        Customers customer = cService.findCustomerByUsername(principal.getName());
        if (customer == null) {
            throw new InvalidAuthenticationException("Customer not found!");
        }
        return customer;
    }
}
