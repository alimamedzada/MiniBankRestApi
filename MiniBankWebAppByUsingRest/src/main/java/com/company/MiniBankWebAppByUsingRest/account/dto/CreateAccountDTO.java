package com.company.MiniBankWebAppByUsingRest.account.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public class CreateAccountDTO {

    @NotBlank(message = "Account type cannot be blank!")
    @Pattern(regexp = "(?i)CHECKING|SAVINGS", message = "Account type must be CHECKING or SAVINGS!")
    private String accountType;

    @NotNull(message = "Initial balance is required!")
    @DecimalMin(value = "0.00", message = "Initial balance cannot be negative!")
    private BigDecimal balance;

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

}
