package com.diego.wallet.domain;

public enum TransferStatus {
    PENDING,
    COMPLETED,
    FAILED,
    REVERSED;

    public boolean canTransitionTo(TransferStatus target) {
        if (target == null) {
            return false;
        }
        return switch (this) {
            case PENDING -> target == COMPLETED || target == FAILED;
            case COMPLETED -> target == REVERSED;
            case FAILED, REVERSED -> false;
        };
    }
}