package com.company.MiniBankWebAppByUsingRest.customer.controller;

import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.transaction.service.inter.TransactionServiceInter;
import com.company.MiniBankWebAppByUsingRest.common.dto.ApiResponse;
import com.company.MiniBankWebAppByUsingRest.customer.dto.ChangePasswordDTO;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomerResponseDTO;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import com.company.MiniBankWebAppByUsingRest.transaction.mapper.TransactionMapper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

@RestController
public class CustomersRestController {

    private final CustomerServiceInter cService;
    private final CustomersMapper cMapper;
    private final TransactionServiceInter tService;
    private final TransactionMapper tMapper;
    private final PasswordEncoder passwordEncoder;

    public CustomersRestController(CustomerServiceInter cService,
                                   TransactionMapper tMapper,
                                   CustomersMapper cMapper,
                                   TransactionServiceInter tService,
                                   PasswordEncoder passwordEncoder) {
        this.tMapper = tMapper;
        this.cMapper = cMapper;
        this.cService = cService;
        this.tService = tService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/customer")
    public ResponseEntity<ApiResponse<CustomerResponseDTO>> showCustomerPage(Principal principal) {
        Customers customerEntity = getAuthenticatedCustomer(principal);

        CustomersDTO customer = cMapper.toDto(customerEntity);
        BigDecimal totalBalance = cService.getTotalBalance(customerEntity.getCustomerId());

        List<TransactionDTO> transactions = tMapper.toDtoList(
                tService.getRecentTransactionsByCustomerId(customerEntity.getCustomerId(), 2));

        for (TransactionDTO tDto : transactions) {
            tDto.setTransactionType(
                    tService.resolveTransactionType(
                            tDto.getFromAccountId(),
                            tDto.getToIban(),
                            customerEntity.getAccounts()
                    )
            );
        }

        CustomerResponseDTO crDto = new CustomerResponseDTO();
        crDto.setCustomer(customer);
        crDto.setTotalBalance(totalBalance);
        crDto.setTransactions(transactions);

        return ResponseEntity.ok(ApiResponse.of(crDto));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordDTO dto, Principal principal) {
        Customers customer = getAuthenticatedCustomer(principal);

        if (customer.isHasLocalPassword()) {
            if (dto.getOldPassword() == null || dto.getOldPassword().isBlank()) {
                throw new IllegalArgumentException("Current password is required.");
            }
            if (!passwordEncoder.matches(dto.getOldPassword(), customer.getPassword())) {
                throw new InvalidAuthenticationException("Current password is incorrect.");
            }
            if (passwordEncoder.matches(dto.getNewPassword(), customer.getPassword())) {
                throw new IllegalArgumentException("New password must be different from the current password.");
            }
            cService.changePassword(customer.getUsername(), passwordEncoder.encode(dto.getNewPassword()));
            return ResponseEntity.ok(ApiResponse.of(null, "Password changed successfully!"));
        }

        cService.changePassword(customer.getUsername(), passwordEncoder.encode(dto.getNewPassword()));
        return ResponseEntity.ok(ApiResponse.of(
                null,
                "Password set successfully! You can now also sign in with your email and password."));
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
