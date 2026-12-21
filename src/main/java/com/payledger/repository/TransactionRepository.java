package com.payledger.repository;

import com.payledger.domain.entity.LedgerTransaction;
import com.payledger.dto.TransactionItemDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<LedgerTransaction, Long> {

    @Query("""
            SELECT new com.payledger.dto.TransactionItemDto(
                t.id, t.type, t.amount, t.referenceId, t.createdAt
            )
            FROM LedgerTransaction t
            WHERE t.wallet.id = :walletId
            ORDER BY t.createdAt DESC
            """)
    Page<TransactionItemDto> findStatementByWalletId(@Param("walletId") Long walletId, Pageable pageable);
}
