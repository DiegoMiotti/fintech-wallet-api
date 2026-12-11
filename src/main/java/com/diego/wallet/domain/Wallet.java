package com.diego.wallet.domain;

import java.math.BigDecimal;
import java.util.Objects;

public class Wallet {
    private final Long id;
    private final String cvu;
    private final Currency currency;
    private BigDecimal balance;
    private WalletStatus status;

    public Wallet(Long id, String cvu, Currency currency, BigDecimal initialBalance) {
        this.id = Objects.requireNonNull(id, "id is required");
        if (cvu == null || cvu.isBlank()) {
            throw new IllegalArgumentException("cvu cannot be blank");
        }
        this.cvu = cvu;
        this.currency = Objects.requireNonNull(currency, "currency is required");
        if (initialBalance == null || initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("initialBalance cannot be negative");
        }
        this.balance = initialBalance;
        this.status = WalletStatus.ACTIVE;
    }
    public void debit(BigDecimal amount) {
        validateActive();
        validatePositiveAmount(amount);
        if (this.balance.compareTo(amount) < 0) {
            throw new InsufficientBalanceException(
                    "Insufficient balance. Current: " + this.balance + ", requested: " + amount
            );
        }
        this.balance = this.balance.subtract(amount);
    }

    public void credit(BigDecimal amount) {
        validateActive();
        validatePositiveAmount(amount);
        this.balance = this.balance.add(amount);
    }

    private void validateActive() {
        if (this.status != WalletStatus.ACTIVE) {
            throw new IllegalStateException("Wallet must be ACTIVE to perform operations");
        }
    }

    private void validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
    }

    public Long getId() {
        return id;
    }

    public String getCvu() {
        return cvu;
    }

    public Currency getCurrency() {
        return currency;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public WalletStatus getStatus() {
        return status;
    }
}
