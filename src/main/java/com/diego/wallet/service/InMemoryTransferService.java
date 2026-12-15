package com.diego.wallet.service;

import com.diego.wallet.domain.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryTransferService {

    private final Map<Long, Wallet> wallets = new HashMap<>();
    private final Map<Long, AccountLimit> limitsByWalletId = new HashMap<>();
    private final Map<Long, Transfer> transfersById = new HashMap<>();
    private final Map<String, Transfer> transfersByIdempotencyKey = new HashMap<>();
    private final List<LedgerEntry> ledger = new ArrayList<>();

    private final AtomicLong transferIdSeq = new AtomicLong(1);
    private final AtomicLong ledgerIdSeq = new AtomicLong(1);

    public void registerWallet(Wallet wallet) {
        Objects.requireNonNull(wallet, "wallet no puede ser nula");
        wallets.put(wallet.getId(), wallet);
    }

    public void registerLimit(AccountLimit limit) {
        Objects.requireNonNull(limit, "limit no puede ser nulo");
        limitsByWalletId.put(limit.getWalletId(), limit);
    }

    public Optional<Wallet> findWalletById(Long walletId) {
        return Optional.ofNullable(wallets.get(walletId));
    }

    public Optional<Transfer> findTransferById(Long transferId) {
        return Optional.ofNullable(transfersById.get(transferId));
    }

    public Transfer executeTransfer(
            String idempotencyKey,
            Long sourceWalletId,
            Long destinationWalletId,
            BigDecimal amount,
            LocalDate today
    ) {
        // 1. Idempotencia: si ya procesamos esta clave, devolvemos la transferencia original
        Optional<Transfer> existing = Optional.ofNullable(transfersByIdempotencyKey.get(idempotencyKey));
        if (existing.isPresent()) {
            return existing.get();
        }

        // 2. Buscar wallets con Optional
        Wallet source = findWalletById(sourceWalletId)
                .orElseThrow(() -> new WalletNotFoundException(sourceWalletId));
        Wallet destination = findWalletById(destinationWalletId)
                .orElseThrow(() -> new WalletNotFoundException(destinationWalletId));

        // 3. Validar moneda compatible antes de crear la transferencia
        if (source.getCurrency() != destination.getCurrency()) {
            throw new CurrencyMismatchException(source.getCurrency(), destination.getCurrency());
        }

        // 4. Crear transferencia en estado PENDING y registrarla
        Long transferId = transferIdSeq.getAndIncrement();
        Transfer transfer = new Transfer(
                transferId,
                idempotencyKey,
                sourceWalletId,
                destinationWalletId,
                amount,
                source.getCurrency()
        );
        transfersById.put(transferId, transfer);
        transfersByIdempotencyKey.put(idempotencyKey, transfer);

        // 5. Ejecutar reglas de negocio, saldo y partida doble
        try {
            // Validar estado de destino antes de tocar el saldo de origen
            if (destination.getStatus() != WalletStatus.ACTIVE) {
                throw new IllegalStateException("La wallet destino no está activa: " + destinationWalletId);
            }

            // Validar límite diario (si la wallet tiene límite configurado)
            Optional<AccountLimit> limitOpt = Optional.ofNullable(limitsByWalletId.get(sourceWalletId));
            if (limitOpt.isPresent() && !limitOpt.get().canSpend(amount, today)) {
                throw new DailyLimitExceededException(amount, limitOpt.get().getRemainingToday(today));
            }

            // Mover saldos (debit valida saldo suficiente y estado activo de origen)
            source.debit(amount);
            destination.credit(amount);

            // Registrar consumo diario solo después de debitar con éxito
            limitOpt.ifPresent(limit -> limit.registerUsage(amount, today));

            // Completar transferencia y escribir partida doble en el ledger inmutable
            transfer.complete();

            ledger.add(LedgerEntry.create(
                    ledgerIdSeq.getAndIncrement(),
                    transferId,
                    sourceWalletId,
                    EntryType.DEBIT,
                    amount,
                    source.getBalance()
            ));
            ledger.add(LedgerEntry.create(
                    ledgerIdSeq.getAndIncrement(),
                    transferId,
                    destinationWalletId,
                    EntryType.CREDIT,
                    amount,
                    destination.getBalance()
            ));

            return transfer;

        } catch (RuntimeException ex) {
            transfer.fail(ex.getMessage());
            throw ex;
        }
    }

    // --- Consultas con Stream ---

    public List<LedgerEntry> getLedgerByWallet(Long walletId) {
        return ledger.stream()
                .filter(entry -> entry.walletId().equals(walletId))
                .sorted(Comparator.comparing(LedgerEntry::createdAt))
                .toList();
    }

    public List<Transfer> getTransfersByStatus(TransferStatus status) {
        return transfersById.values().stream()
                .filter(t -> t.getStatus() == status)
                .toList();
    }

    public BigDecimal getTotalCompletedOutgoing(Long walletId) {
        return transfersById.values().stream()
                .filter(t -> t.getSourceWalletId().equals(walletId))
                .filter(t -> t.getStatus() == TransferStatus.COMPLETED)
                .map(Transfer::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}