package com.company.MiniBankWebAppByUsingRest.security;

import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.customers.service.inter.CustomerServiceInter;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final CustomerServiceInter cService;
    private final PasswordEncoder passwordEncoder;

    public CustomOAuth2UserService(CustomerServiceInter cService, PasswordEncoder passwordEncoder) {
        this.cService = cService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest uReq) {
        OAuth2User oa2User = super.loadUser(uReq);

        String email = oa2User.getAttribute("email");
        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("missing_email", "Email attribute is missing from OAuth2 provider.", null));
        }

        Customers existingCustomer = cService.findCustomerByUsername(email);
        if (existingCustomer == null) {
            Customers newCustomer = new Customers();
            newCustomer.setUsername(email);
            newCustomer.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            newCustomer.setHasLocalPassword(false);

            String fullName = oa2User.getAttribute("name");
            if (fullName != null && !fullName.isBlank()) {
                String[] parts = fullName.trim().split("\\s+", 2);
                newCustomer.setName(parts[0]);
                newCustomer.setSurname(parts.length > 1 ? parts[1] : "");
            } else {
                newCustomer.setName("Google");
                newCustomer.setSurname("User");
            }

            newCustomer.setAge(18);
            newCustomer.setAzeid("AZE00000000");

            cService.addCustomer(newCustomer);
        }

        return oa2User;
    }
}