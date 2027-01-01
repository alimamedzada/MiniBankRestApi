package com.company.MiniBankByUsingSpring.customers.entity;

import com.company.MiniBankByUsingSpring.accounts.entity.Accounts;
import jakarta.persistence.*;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "customers")
public class Customers extends Person implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Basic(optional = false)
    @Column(name = "customer_id")
    private String customerId;

    @Basic(optional = false)
    @Column(name = "username", unique = true, nullable = false)
    private String username;
    @Basic(optional = false)
    @Column(name = "password")
    private String password;

    @Column(name = "has_local_password", nullable = false, columnDefinition = "boolean default true")
    private boolean hasLocalPassword = true;
    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL)
    private List<Accounts> accounts = new ArrayList<>();

    public Customers(String name, String surname, int age, String azeID) {
        super(name, surname, age, azeID);
    }

    public Customers() {

    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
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

    public boolean isHasLocalPassword() {
        return hasLocalPassword;
    }

    public void setHasLocalPassword(boolean hasLocalPassword) {
        this.hasLocalPassword = hasLocalPassword;
    }

    public List<Accounts> getAccounts() {
        return accounts;
    }

    public void setAccounts(List<Accounts> accountsList) {
        this.accounts = accountsList;
    }

    @Override
    public int hashCode() {
        int hash = 0;
        hash += (customerId != null ? customerId.hashCode() : 0);
        return hash;
    }

    @Override
    public boolean equals(Object object) {
        // TODO: Warning - this method won't work in the case the id fields are not set
        if (!(object instanceof Customers)) {
            return false;
        }
        Customers other = (Customers) object;
        if ((this.customerId == null && other.customerId != null) || (this.customerId != null && !this.customerId.equals(other.customerId))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return super.toString() + " | Customer ID: " + customerId + "| Username: " + username + " | Accounts Count: " + (accounts != null ? accounts.size() : 0);
    }
}
