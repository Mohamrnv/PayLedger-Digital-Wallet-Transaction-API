package com.payledger.dto;

import com.payledger.domain.entity.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BalanceOperationResponse(
        Long walletId,
        TransactionType type,
        BigDecimal amount,
        BigDecimal newBalance,
        String currency,
        UUID referenceId,
        Instant timestamp
) {
}
