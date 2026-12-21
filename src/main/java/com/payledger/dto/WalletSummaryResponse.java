package com.payledger.dto;

import com.payledger.domain.entity.WalletStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record WalletSummaryResponse(
        Long walletId,
        Long userId,
        String fullName,
        String email,
        BigDecimal balance,
        String currency,
        WalletStatus status,
        Long version,
        Instant createdAt
) {
}
