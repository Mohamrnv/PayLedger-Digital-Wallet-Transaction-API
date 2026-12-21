package com.payledger.controller;

import com.payledger.dto.AmountRequest;
import com.payledger.dto.BalanceOperationResponse;
import com.payledger.dto.CreateWalletRequest;
import com.payledger.dto.TransactionItemDto;
import com.payledger.dto.UpdateWalletStatusRequest;
import com.payledger.dto.WalletResponse;
import com.payledger.dto.WalletSummaryResponse;
import com.payledger.service.WalletQueryService;
import com.payledger.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wallets")
public class WalletController {

    private final WalletService walletService;
    private final WalletQueryService walletQueryService;

    public WalletController(WalletService walletService, WalletQueryService walletQueryService) {
        this.walletService = walletService;
        this.walletQueryService = walletQueryService;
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

    @GetMapping("/{id}/transactions")
    public ResponseEntity<Page<TransactionItemDto>> getTransactions(
            @PathVariable("id") Long walletId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Page<TransactionItemDto> response = walletQueryService.getTransactions(walletId, page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/summary")
    public ResponseEntity<WalletSummaryResponse> getSummary(@PathVariable("id") Long walletId) {
        WalletSummaryResponse response = walletQueryService.getSummary(walletId);
        return ResponseEntity.ok(response);
    }
}
