package com.diego.wallet.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record LedgerEntry(
        Long id,
        Long transferId,
        Long walletId,
        EntryType entryType,
        BigDecimal amount,
        BigDecimal balanceAfter,
        Instant createdAt
) {
    public LedgerEntry {
        Objects.requireNonNull(transferId, "transferId no puede ser nulo");
        Objects.requireNonNull(walletId, "walletId no puede ser nulo");
        Objects.requireNonNull(entryType, "entryType no puede ser nulo");
        Objects.requireNonNull(amount, "amount no puede ser nulo");
        Objects.requireNonNull(balanceAfter, "balanceAfter no puede ser nulo");
        Objects.requireNonNull(createdAt, "createdAt no puede ser nulo");

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto del asiento debe ser mayor a cero");
        }
        if (balanceAfter.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El saldo resultante no puede ser negativo");
        }
    }

    public static LedgerEntry create(
            Long id,
            Long transferId,
            Long walletId,
            EntryType entryType,
            BigDecimal amount,
            BigDecimal balanceAfter
    ) {
        return new LedgerEntry(
                id, transferId, walletId, entryType, amount, balanceAfter, Instant.now()
        );
    }
}