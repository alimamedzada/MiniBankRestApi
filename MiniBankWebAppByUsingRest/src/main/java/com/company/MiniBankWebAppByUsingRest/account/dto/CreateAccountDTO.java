package com.company.MiniBankWebAppByUsingRest.account.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public class CreateAccountDTO {

    @NotBlank(message = "Account type cannot be blank!")
    @Pattern(regexp = "(?i)CHECKING|SAVINGS", message = "Account type must be CHECKING or SAVINGS!")
    private String accountType;

    @DecimalMin(value = "0.00", message = "Initial deposit cannot be negative!")
    @Digits(integer = 15, fraction = 2, message = "Initial deposit can have at most 2 decimal places!")
    private BigDecimal balance;

    private String sourceAccountId;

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

    public String getSourceAccountId() {
        return sourceAccountId;
    }

    public void setSourceAccountId(String sourceAccountId) {
        this.sourceAccountId = sourceAccountId;
    }
}
