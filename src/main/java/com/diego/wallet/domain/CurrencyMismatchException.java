package com.diego.wallet.domain;

public class CurrencyMismatchException extends RuntimeException {
    public CurrencyMismatchException(Currency source, Currency destination) {
        super("Monedas incompatibles: origen " + source + " vs destino " + destination);
    }
}