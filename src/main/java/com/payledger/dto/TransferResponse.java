package com.payledger.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransferResponse(
        UUID referenceId,
        Long fromWalletId,
        Long toWalletId,
        BigDecimal amount,
        BigDecimal fromWalletNewBalance,
        BigDecimal toWalletNewBalance,
        Instant timestamp
) {
}
