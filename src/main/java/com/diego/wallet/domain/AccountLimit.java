package com.diego.wallet.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public class AccountLimit {

    private final Long id;
    private final Long walletId;
    private BigDecimal dailyLimit;
    private BigDecimal usedToday;
    private LocalDate limitDate;

    public AccountLimit(Long id, Long walletId, BigDecimal dailyLimit, LocalDate limitDate) {
        Objects.requireNonNull(walletId, "walletId no puede ser nulo");
        Objects.requireNonNull(dailyLimit, "dailyLimit no puede ser nulo");
        Objects.requireNonNull(limitDate, "limitDate no puede ser nulo");

        if (dailyLimit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El límite diario debe ser mayor a cero");
        }

        this.id = id;
        this.walletId = walletId;
        this.dailyLimit = dailyLimit;
        this.usedToday = BigDecimal.ZERO;
        this.limitDate = limitDate;
    }

    public void resetIfNewDay(LocalDate today) {
        Objects.requireNonNull(today, "today no puede ser nulo");
        if (today.isAfter(this.limitDate)) {
            this.usedToday = BigDecimal.ZERO;
            this.limitDate = today;
        }
    }

    public boolean canSpend(BigDecimal amount, LocalDate today) {
        validatePositiveAmount(amount);
        resetIfNewDay(today);
        return this.usedToday.add(amount).compareTo(this.dailyLimit) <= 0;
    }

    public void registerUsage(BigDecimal amount, LocalDate today) {
        validatePositiveAmount(amount);
        resetIfNewDay(today);

        BigDecimal projectedUsage = this.usedToday.add(amount);
        if (projectedUsage.compareTo(this.dailyLimit) > 0) {
            throw new IllegalStateException(
                    "Límite diario excedido. Disponible hoy: " + getRemainingToday(today)
            );
        }
        this.usedToday = projectedUsage;
    }

    public BigDecimal getRemainingToday(LocalDate today) {
        resetIfNewDay(today);
        return this.dailyLimit.subtract(this.usedToday);
    }

    public void updateDailyLimit(BigDecimal newLimit) {
        validatePositiveAmount(newLimit);
        this.dailyLimit = newLimit;
    }

    private void validatePositiveAmount(BigDecimal amount) {
        Objects.requireNonNull(amount, "El monto no puede ser nulo");
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor a cero");
        }
    }

    public Long getId() { return id; }
    public Long getWalletId() { return walletId; }
    public BigDecimal getDailyLimit() { return dailyLimit; }
    public BigDecimal getUsedToday() { return usedToday; }
    public LocalDate getLimitDate() { return limitDate; }
}