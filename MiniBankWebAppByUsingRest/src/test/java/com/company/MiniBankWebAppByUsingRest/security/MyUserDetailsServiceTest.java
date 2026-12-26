package com.company.MiniBankWebAppByUsingRest.security;

import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MyUserDetailsServiceTest {

    @Mock
    private CustomerServiceInter customerService;

    @InjectMocks
    private MyUserDetailsService userDetailsService;

    @Test
    void loadUserByUsername_ShouldReturnUserWithRoleUser_WhenCustomerExists() {
        Customers customer = new Customers();
        customer.setUsername("john_doe");
        customer.setPassword("$2a$10$encodedPassword");

        when(customerService.findCustomerByUsername("john_doe")).thenReturn(customer);

        UserDetails result = userDetailsService.loadUserByUsername("john_doe");

        assertEquals("john_doe", result.getUsername());
        assertEquals("$2a$10$encodedPassword", result.getPassword());
        assertTrue(result.getAuthorities().stream()
                .anyMatch(a -> "ROLE_USER".equals(a.getAuthority())));
    }

    @Test
    void loadUserByUsername_ShouldThrowEnglishException_WhenCustomerNotFound() {
        when(customerService.findCustomerByUsername("ghost")).thenReturn(null);

        UsernameNotFoundException ex = assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("ghost"));

        assertEquals("User not found: ghost", ex.getMessage());
    }
}
