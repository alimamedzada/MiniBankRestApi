package com.company.MiniBankByUsingSpring.accounts.entity;

import com.company.MiniBankByUsingSpring.customers.entity.Customers;
import com.company.MiniBankByUsingSpring.transaction.entity.Transaction;
import com.company.MiniBankByUsingSpring.util.IdentifierUtil;
import jakarta.persistence.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "accounts")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "account_type", discriminatorType = DiscriminatorType.STRING)
public class Accounts implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "account_id", nullable = false)
    private String id;

    @Column(name = "balance", nullable = false)
    private BigDecimal balance;

    @Column(name = "create_date", nullable = false)
    private LocalDateTime createDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", referencedColumnName = "customer_id")
    private Customers customer;

    @OneToMany(mappedBy = "fromAccount", fetch = FetchType.LAZY)
    private List<Transaction> transactions;

    @Version
    private Long version;

    public Accounts(BigDecimal balance) {
        this.id = IdentifierUtil.generateAzerbaijanIBANId();
        this.balance = balance;
        this.createDate = LocalDateTime.now();
    }

    public Accounts(String accountId, BigDecimal balance, LocalDateTime createDate) {
        this.id = accountId;
        this.balance = balance;
        this.createDate = createDate;
    }

    public Accounts() {

    }

    public String getId() {
        return id;
    }

    public void setId(String accountId) {
        this.id = accountId;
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

    public Customers getCustomer() {
        return customer;
    }

    public void setCustomer(Customers customer) {
        this.customer = customer;
    }

    public List<Transaction> getTransactions() {
        return transactions;
    }

    public void setTransactions(List<Transaction> transactions) {
        this.transactions = transactions;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public boolean requiresDailyWithdrawalHistory() {
        return false;
    }

    public BigDecimal calculateWithdrawalFee(BigDecimal amount) {
        return BigDecimal.ZERO;
    }

    public void validateWithdrawalTime(LocalDateTime now) {
        // Default: withdrawals are permitted 24/7 (e.g. CheckingAccount)
    }

    public void validateDailyWithdrawalLimit(BigDecimal amount, BigDecimal todayWithdrawn) {
        // Default: no daily percentage withdrawal limit (e.g. CheckingAccount)
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof Accounts other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public String toString() {
        return "Accounts{" +
                "id='" + id + '\'' +
                ", balance=" + balance +
                ", createDate=" + createDate +
                ", customerId=" + (customer != null ? customer.getCustomerId() : null) +
                '}';
    }
}