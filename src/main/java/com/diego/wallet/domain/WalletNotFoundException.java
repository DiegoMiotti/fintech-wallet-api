package com.diego.wallet.domain;

public class WalletNotFoundException extends RuntimeException {
    public WalletNotFoundException(Long walletId) {
        super("Wallet no encontrada con id: " + walletId);
    }
}