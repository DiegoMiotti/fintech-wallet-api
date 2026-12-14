package com.diego.wallet.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public class Transfer {

    private final Long id;
    private final String idempotencyKey;
    private final Long sourceWalletId;
    private final Long destinationWalletId;
    private final BigDecimal amount;
    private final Currency currency;
    private TransferStatus status;
    private String failureReason;
    private final Instant createdAt;
    private Instant updatedAt;

    public Transfer(
            Long id,
            String idempotencyKey,
            Long sourceWalletId,
            Long destinationWalletId,
            BigDecimal amount,
            Currency currency
    ) {
        Objects.requireNonNull(idempotencyKey, "idempotencyKey no puede ser nulo");
        Objects.requireNonNull(sourceWalletId, "sourceWalletId no puede ser nulo");
        Objects.requireNonNull(destinationWalletId, "destinationWalletId no puede ser nulo");
        Objects.requireNonNull(amount, "amount no puede ser nulo");
        Objects.requireNonNull(currency, "currency no puede ser nulo");

        if (idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("idempotencyKey no puede estar vacío");
        }
        if (sourceWalletId.equals(destinationWalletId)) {
            throw new IllegalArgumentException("No se puede transferir a la misma wallet");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto a transferir debe ser mayor a cero");
        }

        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.sourceWalletId = sourceWalletId;
        this.destinationWalletId = destinationWalletId;
        this.amount = amount;
        this.currency = currency;
        this.status = TransferStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void complete() {
        transitionTo(TransferStatus.COMPLETED);
    }

    public void fail(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("El motivo de fallo es obligatorio");
        }
        transitionTo(TransferStatus.FAILED);
        this.failureReason = reason;
    }

    public void reverse() {
        transitionTo(TransferStatus.REVERSED);
    }

    private void transitionTo(TransferStatus nextStatus) {
        if (!this.status.canTransitionTo(nextStatus)) {
            throw new IllegalStateException(
                    "Transición inválida de " + this.status + " a " + nextStatus
            );
        }
        this.status = nextStatus;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Long getSourceWalletId() { return sourceWalletId; }
    public Long getDestinationWalletId() { return destinationWalletId; }
    public BigDecimal getAmount() { return amount; }
    public Currency getCurrency() { return currency; }
    public TransferStatus getStatus() { return status; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}