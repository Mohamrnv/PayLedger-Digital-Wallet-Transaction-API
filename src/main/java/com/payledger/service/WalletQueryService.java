package com.payledger.service;

import com.payledger.domain.entity.User;
import com.payledger.domain.entity.Wallet;
import com.payledger.dto.TransactionItemDto;
import com.payledger.dto.WalletSummaryResponse;
import com.payledger.exception.WalletNotFoundException;
import com.payledger.repository.TransactionRepository;
import com.payledger.repository.WalletRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class WalletQueryService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    public WalletQueryService(
            WalletRepository walletRepository,
            TransactionRepository transactionRepository
    ) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public Page<TransactionItemDto> getTransactions(Long walletId, int page, int size) {
        if (!walletRepository.existsById(walletId)) {
            throw new WalletNotFoundException(walletId);
        }

        if (page < 0) {
            throw new IllegalArgumentException("page must be 0 or greater");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("size must be between 1 and 100");
        }

        Pageable pageable = PageRequest.of(page, size);
        return transactionRepository.findStatementByWalletId(walletId, pageable);
    }

    @Transactional(readOnly = true)
    public WalletSummaryResponse getSummary(Long walletId) {
        
        Optional<Wallet> optionalWallet = walletRepository.findWithUserById(walletId);
        if (optionalWallet.isEmpty()) {
            throw new WalletNotFoundException(walletId);
        }

        Wallet wallet = optionalWallet.get();
        User owner = wallet.getUser();

        return new WalletSummaryResponse(
                wallet.getId(),
                owner.getId(),
                owner.getFullName(),
                owner.getEmail(),
                wallet.getBalance(),
                wallet.getCurrency(),
                wallet.getStatus(),
                wallet.getVersion(),
                wallet.getCreatedAt()
        );
    }
}
