package com.company.MiniBankWebAppByUsingRest.auth.controller;

import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankWebAppByUsingRest.auth.dto.RegisterDTO;
import com.company.MiniBankWebAppByUsingRest.common.dto.ApiResponse;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RegisterRestController {

    private final PasswordEncoder passwordEncoder;
    private final CustomerServiceInter cService;
    private final CustomersMapper cMapper;

    public RegisterRestController(PasswordEncoder passwordEncoder,
                                  CustomerServiceInter cService,
                                  CustomersMapper cMapper) {
        this.passwordEncoder = passwordEncoder;
        this.cMapper = cMapper;
        this.cService = cService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<CustomersDTO>> addCustomer(@Valid @RequestBody RegisterDTO rDto) {
        if (cService.findCustomerByUsername(rDto.getUsername()) != null) {
            throw new IllegalStateException("Username is already taken.");
        }

        CustomersDTO cDto = cMapper.toDtoFromRegister(rDto);
        Customers customer = cMapper.toEntity(cDto);
        // Prevent client-supplied customerId from overwriting an existing customer record
        customer.setCustomerId(null);
        customer.setPassword(passwordEncoder.encode(rDto.getPassword()));

        cService.addCustomer(customer, rDto.getAccountType());

        CustomersDTO createdDto = cMapper.toDto(customer);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of(createdDto, "The customer has been successfully added."));
    }
}
