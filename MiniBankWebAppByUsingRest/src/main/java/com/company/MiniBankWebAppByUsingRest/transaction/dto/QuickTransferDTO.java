package com.company.MiniBankWebAppByUsingRest.transaction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class QuickTransferDTO {

    private String customerId;

    @NotBlank(message = "Recipient IBAN cannot be blank!")
    private String toIban;

    private String transactionType;

    @NotNull(message = "Transfer amount is required!")
    @DecimalMin(value = "0.01", message = "Transfer amount must be greater than zero!")
    private BigDecimal amount;

    public String getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getToIban() {
        return toIban;
    }

    public void setToIban(String toIban) {
        this.toIban = toIban;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

}
