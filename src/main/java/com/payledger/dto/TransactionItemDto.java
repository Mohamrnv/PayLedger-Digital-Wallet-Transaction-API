package com.payledger.dto;

import com.payledger.domain.entity.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionItemDto(
        Long id,
        TransactionType type,
        BigDecimal amount,
        UUID referenceId,
        Instant createdAt
) {
}
