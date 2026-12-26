package com.company.MiniBankWebAppByUsingRest.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterDTO {

    @Min(value = 18, message = "Customer must be at least 18 years old!")
    private int age;

    @NotBlank(message = "Name cannot be blank!")
    private String name;

    @NotBlank(message = "Aze ID cannot be blank!")
    private String azeid;

    @NotBlank(message = "Surname cannot be blank!")
    private String surname;

    @NotBlank(message = "Username cannot be blank!")
    private String username;

    @NotBlank(message = "Password cannot be blank!")
    @Size(min = 6, message = "Password must be at least 6 characters long!")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    private String customerId;

    @NotBlank(message = "Account type cannot be blank!")
    @Pattern(regexp = "(?i)CHECKING|SAVINGS", message = "Account type must be CHECKING or SAVINGS!")
    private String accountType;

    public RegisterDTO() {
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAzeid() {
        return azeid;
    }

    public void setAzeid(String azeid) {
        this.azeid = azeid;
    }

    public String getSurname() {
        return surname;
    }

    public void setSurname(String surname) {
        this.surname = surname;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

}
