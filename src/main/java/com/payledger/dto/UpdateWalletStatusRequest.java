package com.payledger.dto;

import com.payledger.domain.entity.WalletStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateWalletStatusRequest(
        @NotNull(message = "status is required")
        WalletStatus status,

        @NotNull(message = "expectedVersion is required")
        Long expectedVersion
) {
}
