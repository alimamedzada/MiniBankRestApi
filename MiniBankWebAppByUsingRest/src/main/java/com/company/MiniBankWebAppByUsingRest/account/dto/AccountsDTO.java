package com.company.MiniBankWebAppByUsingRest.account.dto;

import com.company.MiniBankWebAppByUsingRest.transaction.dto.TransactionDTO;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class AccountsDTO {

    @Min(value = 0, message = "Initial Balance can't be less than zero!")
    private BigDecimal balance;

    private String id;
    private LocalDateTime createDate;
    private String customerId;
    private List<TransactionDTO> transactions = new ArrayList<>();
    private String customerUsername;

    @NotNull
    @NotBlank(message = "Account Type can't blank!")
    private String accountType;

    public AccountsDTO() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public LocalDateTime getCreateDate() {
        return createDate;
    }

    public void setCreateDate(LocalDateTime createDate) {
        this.createDate = createDate;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public List<TransactionDTO> getTransactions() {
        return transactions;
    }

    public void setTransactions(List<TransactionDTO> transactions) {
        this.transactions = transactions;
    }

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

    public String getCustomerUsername() {
        return customerUsername;
    }

    public void setCustomerUsername(String customerUsername) {
        this.customerUsername = customerUsername;
    }

//    public AccountsDTO(Accounts account) {
//        this.id = account.getId();
//        this.balance = account.getBalance();
//        this.createDate = account.getCreateDate();
//        if (account.getCustomer() != null) {
//            this.customerId = account.getCustomer().getCustomerId();
//        }
//        List<Transaction> t = account.getTransactions();
//        for (Transaction tr : t) {
//            transactions.add(new TransactionDTO(tr));
//        }
//    }
//    public Accounts toEntity(CustomerServiceInter customerService) {
//        Accounts acc = new Accounts();
//        acc.setId(this.id);
//        acc.setBalance(this.balance);
//        acc.setCreateDate(this.createDate);
//        if (this.customerId != null) {
//            Customers tempCustomer = customerService.getCustomerById(customerId);
//            tempCustomer.setCustomerId(this.customerId);
//            acc.setCustomer(tempCustomer);
//        }
//        List<Transaction> tNew = new ArrayList<>();
//
//        for (TransactionDTO tt : transactions) {

////            tNew.add(tt.toEntity());
//        }
//        acc.setTransactions(tNew);
//        return acc;
//    }
}
