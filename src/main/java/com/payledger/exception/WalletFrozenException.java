package com.payledger.exception;

public class WalletFrozenException extends RuntimeException {

    public WalletFrozenException(Long walletId) {
        super("Wallet is frozen and cannot process transactions: " + walletId);
    }
}
