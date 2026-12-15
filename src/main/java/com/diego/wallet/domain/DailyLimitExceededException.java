package com.diego.wallet.domain;

import java.math.BigDecimal;

public class DailyLimitExceededException extends RuntimeException {
    public DailyLimitExceededException(BigDecimal requested, BigDecimal remaining) {
        super("Límite diario excedido. Solicitado: " + requested + ", disponible hoy: " + remaining);
    }
}