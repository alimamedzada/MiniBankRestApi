package com.company.MiniBankWebAppByUsingRest.auth.controller;

import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import com.company.MiniBankWebAppByUsingRest.auth.dto.RegisterDTO;
import com.company.MiniBankWebAppByUsingRest.common.dto.ApiResponse;
import com.company.MiniBankWebAppByUsingRest.customer.dto.CustomersDTO;
import com.company.MiniBankWebAppByUsingRest.customer.mapper.CustomersMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegisterRestControllerTest {

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CustomerServiceInter customerService;

    @Mock
    private CustomersMapper customersMapper;

    @InjectMocks
    private RegisterRestController registerRestController;

    @Test
    void addCustomer_ShouldIgnoreClientSuppliedCustomerIdAndReturnCreated() {
        RegisterDTO registerDto = new RegisterDTO();
        registerDto.setCustomerId("VICTIM_ID_SPOOFED");
        registerDto.setUsername("new_user");
        registerDto.setPassword("secret123");
        registerDto.setAccountType("CHECKING");

        CustomersDTO mappedDto = new CustomersDTO();
        mappedDto.setCustomerId("VICTIM_ID_SPOOFED");
        mappedDto.setUsername("new_user");

        Customers entity = new Customers();
        entity.setCustomerId("VICTIM_ID_SPOOFED");
        entity.setUsername("new_user");

        CustomersDTO createdDto = new CustomersDTO();
        createdDto.setUsername("new_user");

        when(customerService.findCustomerByUsername("new_user")).thenReturn(null);
        when(customersMapper.toDtoFromRegister(registerDto)).thenReturn(mappedDto);
        when(customersMapper.toEntity(mappedDto)).thenReturn(entity);
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$encoded");
        when(customersMapper.toDto(entity)).thenReturn(createdDto);

        ResponseEntity<ApiResponse<CustomersDTO>> response = registerRestController.addCustomer(registerDto);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(createdDto, response.getBody().getObj());
        assertNull(entity.getCustomerId());
        assertEquals("$2a$10$encoded", entity.getPassword());
        verify(customerService).addCustomer(entity, "CHECKING");
    }

    @Test
    void addCustomer_ShouldThrowConflict_WhenUsernameAlreadyExists() {
        RegisterDTO registerDto = new RegisterDTO();
        registerDto.setUsername("existing_user");
        registerDto.setPassword("secret123");

        when(customerService.findCustomerByUsername("existing_user")).thenReturn(new Customers());

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> registerRestController.addCustomer(registerDto));

        assertEquals("Username is already taken.", ex.getMessage());
        verify(customerService, never()).addCustomer(any(), anyString());
    }

    @Test
    void registerDtoValidation_ShouldRequireAtLeastEightCharacterPassword() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        RegisterDTO dto = new RegisterDTO();
        dto.setName("John");
        dto.setSurname("Doe");
        dto.setAzeid("AZE1234567");
        dto.setAge(25);
        dto.setUsername("john_doe");
        dto.setAccountType("CHECKING");
        dto.setPassword("short77"); // 7 characters -> should fail

        Set<ConstraintViolation<RegisterDTO>> shortViolations = validator.validate(dto);
        assertFalse(shortViolations.isEmpty());
        assertTrue(shortViolations.stream()
                .anyMatch(v -> "password".equals(v.getPropertyPath().toString())));

        dto.setPassword("strong88"); // 8 characters -> should pass
        Set<ConstraintViolation<RegisterDTO>> validViolations = validator.validate(dto);
        assertTrue(validViolations.isEmpty());
    }
}
