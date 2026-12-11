package com.diego;

import com.diego.wallet.domain.Currency;
import com.diego.wallet.domain.InsufficientBalanceException;
import com.diego.wallet.domain.TransferStatus;
import com.diego.wallet.domain.Wallet;

import java.math.BigDecimal;

public class Main {
    public static void main(String[] args) {
        System.out.println("PENDING -> COMPLETED: " + TransferStatus.PENDING.canTransitionTo(TransferStatus.COMPLETED));
        System.out.println("PENDING -> REVERSED: " + TransferStatus.PENDING.canTransitionTo(TransferStatus.REVERSED));

        Wallet wallet = new Wallet(1L, "0000003100012345678901", Currency.ARS, new BigDecimal("5000.00"));
        System.out.println("Saldo inicial: " + wallet.getBalance());

        wallet.debit(new BigDecimal("1500.00"));
        wallet.credit(new BigDecimal("500.00"));
        System.out.println("Saldo tras débito y crédito: " + wallet.getBalance());

        try {
            wallet.debit(new BigDecimal("9000.00"));
        } catch (InsufficientBalanceException e) {
            System.out.println("Bloqueo correcto: " + e.getMessage());
        }

        System.out.println("Saldo final intacto: " + wallet.getBalance());
    }
}