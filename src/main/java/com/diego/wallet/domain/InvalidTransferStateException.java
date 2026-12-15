package com.diego.wallet.domain;

public class InvalidTransferStateException extends RuntimeException {
    public InvalidTransferStateException(TransferStatus from, TransferStatus to) {
        super("Transición de estado inválida: " + from + " -> " + to);
    }
}