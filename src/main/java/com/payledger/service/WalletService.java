package com.payledger.service;

import com.payledger.domain.entity.User;
import com.payledger.domain.entity.Wallet;
import com.payledger.dto.CreateWalletRequest;
import com.payledger.dto.WalletResponse;
import com.payledger.exception.DuplicateEmailException;
import com.payledger.repository.UserRepository;
import com.payledger.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WalletService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;

    public WalletService(UserRepository userRepository, WalletRepository walletRepository) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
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
