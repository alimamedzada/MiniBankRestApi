package com.company.MiniBankByUsingSpring.accounts.entity;

import com.company.MiniBankByUsingSpring.accounts.exception.WithdrawalLimitExceededException;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@DiscriminatorValue("SAVINGS")
public class SavingsAccount extends Accounts {

    public static final BigDecimal FEE_THRESHOLD = new BigDecimal("500.00");
    public static final BigDecimal EXCESS_FEE_RATE = new BigDecimal("0.02");
    public static final BigDecimal DAILY_LIMIT_RATE = new BigDecimal("0.20");
    public static final BigDecimal SMALL_BALANCE_THRESHOLD = new BigDecimal("50.00");
    public static final LocalTime NIGHT_RESTRICTION_END = LocalTime.of(6, 0);

    public SavingsAccount(BigDecimal balance) {
        super(balance);
    }

    public SavingsAccount() {
    }

    @Override
    public boolean requiresDailyWithdrawalHistory() {
        return true;
    }

    @Override
    public BigDecimal calculateWithdrawalFee(BigDecimal amount) {
        if (amount == null || amount.compareTo(FEE_THRESHOLD) <= 0) {
            return BigDecimal.ZERO;
        }
        return amount.subtract(FEE_THRESHOLD)
                .multiply(EXCESS_FEE_RATE)
                .setScale(2, RoundingMode.HALF_EVEN);
    }

    @Override
    public void validateWithdrawalTime(LocalDateTime now) {
        if (now != null && now.toLocalTime().isBefore(NIGHT_RESTRICTION_END)) {
            throw new WithdrawalLimitExceededException(
                    "Withdrawals from Savings accounts are not allowed between 00:00 and 06:00.");
        }
    }

    @Override
    public void validateDailyWithdrawalLimit(BigDecimal amount, BigDecimal todayWithdrawn) {
        BigDecimal alreadyWithdrawn = todayWithdrawn != null ? todayWithdrawn : BigDecimal.ZERO;
        BigDecimal currentBalance = getBalance() != null ? getBalance() : BigDecimal.ZERO;
        BigDecimal openingBalance = currentBalance.add(alreadyWithdrawn);

        if (openingBalance.compareTo(SMALL_BALANCE_THRESHOLD) < 0) {
            return;
        }

        BigDecimal dailyLimit = openingBalance
                .multiply(DAILY_LIMIT_RATE)
                .setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal projectedTotal = alreadyWithdrawn.add(amount);

        if (projectedTotal.compareTo(dailyLimit) > 0) {
            BigDecimal remainingLimit = dailyLimit.subtract(alreadyWithdrawn).max(BigDecimal.ZERO);
            throw new WithdrawalLimitExceededException(
                    "Daily withdrawal limit (20% of balance) exceeded for Savings account. "
                            + "Remaining daily limit: " + remainingLimit + " AZN.");
        }
    }
}
