package com.diego;

import com.diego.wallet.domain.AccountLimit;
import com.diego.wallet.domain.Currency;
import com.diego.wallet.domain.EntryType;
import com.diego.wallet.domain.InsufficientBalanceException;
import com.diego.wallet.domain.LedgerEntry;
import com.diego.wallet.domain.Transfer;
import com.diego.wallet.domain.TransferStatus;
import com.diego.wallet.domain.Wallet;

import java.math.BigDecimal;
import java.time.LocalDate;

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

        LocalDate today = LocalDate.now();

        Transfer transfer = new Transfer(
                100L, "idem-key-001", 1L, 2L, new BigDecimal("25000.00"), Currency.ARS
        );
        transfer.complete();
        System.out.println("Transfer status: " + transfer.getStatus());

        LedgerEntry debit = LedgerEntry.create(
                1L, transfer.getId(), 1L, EntryType.DEBIT,
                new BigDecimal("25000.00"), new BigDecimal("75000.00")
        );
        LedgerEntry credit = LedgerEntry.create(
                2L, transfer.getId(), 2L, EntryType.CREDIT,
                new BigDecimal("25000.00"), new BigDecimal("25000.00")
        );
        System.out.println(debit);
        System.out.println(credit);

        AccountLimit limit = new AccountLimit(1L, 1L, new BigDecimal("50000.00"), today);
        limit.registerUsage(new BigDecimal("25000.00"), today);
        System.out.println("Disponible hoy: " + limit.getRemainingToday(today));
        System.out.println("Disponible mañana: " + limit.getRemainingToday(today.plusDays(1)));
    }
}