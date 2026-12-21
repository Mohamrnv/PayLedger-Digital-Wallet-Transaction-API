package com.payledger.service;

import com.payledger.domain.entity.LedgerTransaction;
import com.payledger.domain.entity.TransactionType;
import com.payledger.domain.entity.User;
import com.payledger.domain.entity.Wallet;
import com.payledger.domain.entity.WalletStatus;
import com.payledger.dto.AmountRequest;
import com.payledger.dto.BalanceOperationResponse;
import com.payledger.dto.CreateWalletRequest;
import com.payledger.dto.UpdateWalletStatusRequest;
import com.payledger.dto.WalletResponse;
import com.payledger.exception.DuplicateEmailException;
import com.payledger.exception.InsufficientBalanceException;
import com.payledger.exception.WalletFrozenException;
import com.payledger.exception.WalletNotFoundException;
import com.payledger.repository.TransactionRepository;
import com.payledger.repository.UserRepository;
import com.payledger.repository.WalletRepository;
import jakarta.persistence.EntityManager;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.UUID;

@Service
public class WalletService {

    private static final int MONETARY_SCALE = 4;
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_EVEN;

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final EntityManager entityManager;

    public WalletService(
            UserRepository userRepository,
            WalletRepository walletRepository,
            TransactionRepository transactionRepository,
            EntityManager entityManager
    ) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.entityManager = entityManager;
    }

    @Transactional
    public WalletResponse createWallet(CreateWalletRequest request) {
        String currency = resolveCurrency(request.currency());
        String email = request.email().trim().toLowerCase();
        String fullName = request.fullName().trim();

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }

        User user = new User(fullName, email);
        user = userRepository.save(user);

        Wallet wallet = new Wallet(user, currency);
        wallet = walletRepository.save(wallet);

        return new WalletResponse(
                wallet.getId(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                wallet.getBalance(),
                wallet.getCurrency(),
                wallet.getStatus(),
                wallet.getVersion(),
                wallet.getCreatedAt()
        );
    }

    @Transactional
    public BalanceOperationResponse deposit(Long walletId, AmountRequest request) {
        entityManager.createNativeQuery("SET LOCAL lock_timeout = '3s'").executeUpdate();

        Optional<Wallet> optionalWallet = walletRepository.findByIdForUpdate(walletId);
        if (optionalWallet.isEmpty()) {
            throw new WalletNotFoundException(walletId);
        }

        Wallet wallet = optionalWallet.get();
        if (wallet.getStatus() != WalletStatus.ACTIVE) {
            throw new WalletFrozenException(walletId);
        }

        BigDecimal normalizedAmount = request.amount().setScale(MONETARY_SCALE, ROUNDING_MODE);
        BigDecimal newBalance = wallet.getBalance().add(normalizedAmount);

        wallet.setBalance(newBalance);

        UUID referenceId = UUID.randomUUID();
        LedgerTransaction transaction = new LedgerTransaction(
                wallet,
                TransactionType.DEPOSIT,
                normalizedAmount,
                referenceId
        );
        transaction = transactionRepository.save(transaction);

        return new BalanceOperationResponse(
                wallet.getId(),
                TransactionType.DEPOSIT,
                normalizedAmount,
                wallet.getBalance(),
                wallet.getCurrency(),
                referenceId,
                transaction.getCreatedAt()
        );
    }

    @Transactional
    public BalanceOperationResponse withdraw(Long walletId, AmountRequest request) {
    
        entityManager.createNativeQuery("SET LOCAL lock_timeout = '3s'").executeUpdate();

        Optional<Wallet> optionalWallet = walletRepository.findByIdForUpdate(walletId);
        if (optionalWallet.isEmpty()) {
            throw new WalletNotFoundException(walletId);
        }

        Wallet wallet = optionalWallet.get();
        if (wallet.getStatus() != WalletStatus.ACTIVE) {
            throw new WalletFrozenException(walletId);
        }

        BigDecimal normalizedAmount = request.amount().setScale(MONETARY_SCALE, ROUNDING_MODE);
        if (wallet.getBalance().compareTo(normalizedAmount) < 0) {
            throw new InsufficientBalanceException(walletId);
        }

        BigDecimal newBalance = wallet.getBalance().subtract(normalizedAmount);

    
        wallet.setBalance(newBalance);

        UUID referenceId = UUID.randomUUID();
        LedgerTransaction transaction = new LedgerTransaction(
                wallet,
                TransactionType.WITHDRAWAL,
                normalizedAmount,
                referenceId
        );
        transaction = transactionRepository.save(transaction);

        return new BalanceOperationResponse(
                wallet.getId(),
                TransactionType.WITHDRAWAL,
                normalizedAmount,
                wallet.getBalance(),
                wallet.getCurrency(),
                referenceId,
                transaction.getCreatedAt()
        );
    }

    @Transactional
    public WalletResponse updateStatus(Long walletId, UpdateWalletStatusRequest request) {
        
        Optional<Wallet> optionalWallet = walletRepository.findById(walletId);
        if (optionalWallet.isEmpty()) {
            throw new WalletNotFoundException(walletId);
        }

        Wallet wallet = optionalWallet.get();
        if (!wallet.getVersion().equals(request.expectedVersion())) {
            throw new ObjectOptimisticLockingFailureException(Wallet.class, walletId);
        }

        
        wallet.setStatus(request.status());

       
        entityManager.flush();

        User owner = wallet.getUser();
        return new WalletResponse(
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

    private String resolveCurrency(String rawCurrency) {
        if (rawCurrency == null || rawCurrency.isBlank()) {
            return "EGP";
        }

        String normalized = rawCurrency.trim().toUpperCase();
        if (normalized.length() != 3) {
            throw new IllegalArgumentException("Currency must be a 3-letter uppercase code (e.g. EGP, USD)");
        }

        for (int i = 0; i < normalized.length(); i++) {
            char ch = normalized.charAt(i);
            if (ch < 'A' || ch > 'Z') {
                throw new IllegalArgumentException("Currency must contain only uppercase letters A-Z");
            }
        }

        return normalized;
    }
}
