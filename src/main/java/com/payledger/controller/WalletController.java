package com.payledger.controller;

import com.payledger.dto.AmountRequest;
import com.payledger.dto.BalanceOperationResponse;
import com.payledger.dto.CreateWalletRequest;
import com.payledger.dto.UpdateWalletStatusRequest;
import com.payledger.dto.WalletResponse;
import com.payledger.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wallets")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @PostMapping
    public ResponseEntity<WalletResponse> createWallet(@Valid @RequestBody CreateWalletRequest request) {
        WalletResponse response = walletService.createWallet(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/deposit")
    public ResponseEntity<BalanceOperationResponse> deposit(
            @PathVariable("id") Long walletId,
            @Valid @RequestBody AmountRequest request
    ) {
        BalanceOperationResponse response = walletService.deposit(walletId, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/withdraw")
    public ResponseEntity<BalanceOperationResponse> withdraw(
            @PathVariable("id") Long walletId,
            @Valid @RequestBody AmountRequest request
    ) {
        BalanceOperationResponse response = walletService.withdraw(walletId, request);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<WalletResponse> updateStatus(
            @PathVariable("id") Long walletId,
            @Valid @RequestBody UpdateWalletStatusRequest request
    ) {
        WalletResponse response = walletService.updateStatus(walletId, request);
        return ResponseEntity.ok(response);
    }
}
