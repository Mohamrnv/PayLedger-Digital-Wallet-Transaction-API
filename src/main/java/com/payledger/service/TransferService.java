package com.payledger.service;

import com.payledger.domain.entity.LedgerTransaction;
import com.payledger.domain.entity.TransactionType;
import com.payledger.domain.entity.Wallet;
import com.payledger.domain.entity.WalletStatus;
import com.payledger.dto.TransferRequest;
import com.payledger.dto.TransferResponse;
import com.payledger.exception.InsufficientBalanceException;
import com.payledger.exception.WalletFrozenException;
import com.payledger.exception.WalletNotFoundException;
import com.payledger.repository.TransactionRepository;
import com.payledger.repository.WalletRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransferService {

    private static final int MONETARY_SCALE = 4;
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_EVEN;

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final EntityManager entityManager;

    public TransferService(
            WalletRepository walletRepository,
            TransactionRepository transactionRepository,
            EntityManager entityManager
    ) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.entityManager = entityManager;
    }

    @Transactional
    public TransferResponse transfer(TransferRequest request) {
        Long fromWalletId = request.fromWalletId();
        Long toWalletId = request.toWalletId();

        if (fromWalletId.equals(toWalletId)) {
            throw new IllegalArgumentException("Cannot transfer funds to the same wallet");
        }

        entityManager.createNativeQuery("SET LOCAL lock_timeout = '3s'").executeUpdate();

        Long firstId = Math.min(fromWalletId, toWalletId);
        Long secondId = Math.max(fromWalletId, toWalletId);

        Optional<Wallet> optionalFirst = walletRepository.findByIdForUpdate(firstId);
        if (optionalFirst.isEmpty()) {
            throw new WalletNotFoundException(firstId);
        }

        Optional<Wallet> optionalSecond = walletRepository.findByIdForUpdate(secondId);
        if (optionalSecond.isEmpty()) {
            throw new WalletNotFoundException(secondId);
        }

        Wallet firstWallet = optionalFirst.get();
        Wallet secondWallet = optionalSecond.get();

        Wallet fromWallet;
        Wallet toWallet;
        if (fromWalletId.equals(firstId)) {
            fromWallet = firstWallet;
            toWallet = secondWallet;
        } else {
            fromWallet = secondWallet;
            toWallet = firstWallet;
        }

        if (fromWallet.getStatus() != WalletStatus.ACTIVE) {
            throw new WalletFrozenException(fromWalletId);
        }

        if (toWallet.getStatus() != WalletStatus.ACTIVE) {
            throw new WalletFrozenException(toWalletId);
        }

        if (!fromWallet.getCurrency().equals(toWallet.getCurrency())) {
            throw new IllegalArgumentException("Cannot transfer between wallets with different currencies");
        }

        BigDecimal normalizedAmount = request.amount().setScale(MONETARY_SCALE, ROUNDING_MODE);
        if (fromWallet.getBalance().compareTo(normalizedAmount) < 0) {
            throw new InsufficientBalanceException(fromWalletId);
        }

        BigDecimal fromNewBalance = fromWallet.getBalance().subtract(normalizedAmount);
        BigDecimal toNewBalance = toWallet.getBalance().add(normalizedAmount);

        fromWallet.setBalance(fromNewBalance);
        toWallet.setBalance(toNewBalance);

        UUID referenceId = UUID.randomUUID();
        LedgerTransaction outTransaction = new LedgerTransaction(
                fromWallet,
                TransactionType.TRANSFER_OUT,
                normalizedAmount,
                referenceId
        );
        LedgerTransaction inTransaction = new LedgerTransaction(
                toWallet,
                TransactionType.TRANSFER_IN,
                normalizedAmount,
                referenceId
        );

        outTransaction = transactionRepository.save(outTransaction);
        transactionRepository.save(inTransaction);

        return new TransferResponse(
                referenceId,
                fromWallet.getId(),
                toWallet.getId(),
                normalizedAmount,
                fromWallet.getBalance(),
                toWallet.getBalance(),
                outTransaction.getCreatedAt()
        );
    }
}
