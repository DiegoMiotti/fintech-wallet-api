package com.diego;

import com.diego.wallet.domain.AccountLimit;
import com.diego.wallet.domain.Currency;
import com.diego.wallet.domain.DailyLimitExceededException;
import com.diego.wallet.domain.EntryType;
import com.diego.wallet.domain.InsufficientBalanceException;
import com.diego.wallet.domain.LedgerEntry;
import com.diego.wallet.domain.Transfer;
import com.diego.wallet.domain.TransferStatus;
import com.diego.wallet.domain.Wallet;
import com.diego.wallet.service.InMemoryTransferService;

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

        Wallet walletOrigen = new Wallet(
                2L, "0000003100012345678902", Currency.ARS, new BigDecimal("100000.00")
        );
        Wallet walletDestino = new Wallet(
                3L, "0000003100012345678903", Currency.ARS, new BigDecimal("10000.00")
        );
        InMemoryTransferService service = new InMemoryTransferService();
        service.registerWallet(walletOrigen);
        service.registerWallet(walletDestino);
        service.registerLimit(new AccountLimit(1L, walletOrigen.getId(), new BigDecimal("60000.00"), today));

        // 1. Transferencia exitosa
        Transfer t1 = service.executeTransfer(
                "key-001", walletOrigen.getId(), walletDestino.getId(), new BigDecimal("40000.00"), today
        );
        System.out.println("T1 estado: " + t1.getStatus());

        // 2. Reintento con la misma idempotencyKey (no vuelve a debitar)
        Transfer t1Retry = service.executeTransfer(
                "key-001", walletOrigen.getId(), walletDestino.getId(), new BigDecimal("40000.00"), today
        );
        System.out.println("Idempotencia OK (mismo ID): " + t1.getId().equals(t1Retry.getId()));
        System.out.println("Saldo origen: " + walletOrigen.getBalance());
        System.out.println("Saldo destino: " + walletDestino.getBalance());

        // 3. Intento que excede el límite diario (40k usados + 30k > 60k)
        try {
            service.executeTransfer(
                    "key-002", walletOrigen.getId(), walletDestino.getId(), new BigDecimal("30000.00"), today
            );
        } catch (DailyLimitExceededException ex) {
            System.out.println("Bloqueo límite diario OK: " + ex.getMessage());
        }

        // 4. Consultas con Stream
        System.out.println("Total completado saliente: " + service.getTotalCompletedOutgoing(walletOrigen.getId()));
        System.out.println("Transferencias FAILED: " + service.getTransfersByStatus(TransferStatus.FAILED).size());
        System.out.println("Asientos ledger origen: " + service.getLedgerByWallet(walletOrigen.getId()));
    }
}