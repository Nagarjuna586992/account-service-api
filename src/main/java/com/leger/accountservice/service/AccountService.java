package com.leger.accountservice.service;

import com.leger.accountservice.api.dto.AccountDetailsResponse;
import com.leger.accountservice.api.dto.BalanceResponse;
import com.leger.accountservice.api.dto.TransactionRequest;

import com.leger.accountservice.api.dto.TransactionResponse;
import com.leger.accountservice.entity.AccountEntity;
import com.leger.accountservice.entity.AccountTransactionEntity;
import com.leger.accountservice.repo.AccountRepository;
import com.leger.accountservice.repo.AccountTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class AccountService {

    private  AccountRepository accounts;
    private  AccountTransactionRepository txns;

    @Transactional
    public TransactionResponse apply(String accountId, TransactionRequest req) {
        // Idempotency check
        var existing = txns.findByIdempotencyKey(req.idempotencyKey());
        if (existing.isPresent()) {
            var acc = accounts.findById(accountId).orElseThrow();
            return TransactionResponse.builder()
                    .transactionId(existing.get().getTransactionId())
                    .accountId(accountId)
                    .newBalance(acc.getBalance())
                    .appliedAt(existing.get().getAppliedAt())
                    .status("duplicate")
                    .build();
        }

        var acc = accounts.findById(accountId).orElseGet(() ->
                accounts.save(AccountEntity.builder()
                        .id(accountId)
                        .currency(req.currency())
                        .balance(BigDecimal.ZERO)
                        .build())
        );

        // Apply to running balance (out-of-order events still recorded with eventTimestamp)
        if ("DEBIT".equalsIgnoreCase(req.type())) {
            acc.setBalance(acc.getBalance().subtract(req.amount()));
        } else {
            acc.setBalance(acc.getBalance().add(req.amount()));
        }
        accounts.save(acc);

        var txn = AccountTransactionEntity.builder()
                .transactionId(req.transactionId())
                .accountId(accountId)
                .type(req.type().toUpperCase())
                .amount(req.amount())
                .currency(req.currency())
                .eventTimestamp(req.eventTimestamp())
                .idempotencyKey(req.idempotencyKey())
                .appliedAt(OffsetDateTime.now())
                .build();
        txns.save(txn);

        return TransactionResponse.builder()
                .transactionId(req.transactionId())
                .accountId(accountId)
                .newBalance(acc.getBalance())
                .appliedAt(txn.getAppliedAt())
                .status("applied")
                .build();
    }

    @Transactional(readOnly = true)
    public BalanceResponse balance(String accountId) {
        var acc = accounts.findById(accountId).orElseThrow();
        // Strong correctness: sum over transactions regardless of arrival order.
        var all = txns.findByAccountIdOrderByEventTimestampDesc(accountId);
        var sum = all.stream().map(t -> "DEBIT".equals(t.getType())
                        ? t.getAmount().negate() : t.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return BalanceResponse.builder()
                .accountId(accountId)
                .balance(sum)
                .currency(acc.getCurrency())
                .asOf(OffsetDateTime.now())
                .build();
    }

    @Transactional(readOnly = true)
    public AccountDetailsResponse details(String accountId) {
        var acc = accounts.findById(accountId).orElseThrow();
        var list = txns.findByAccountIdOrderByEventTimestampDesc(accountId).stream()
                .map(t -> AccountDetailsResponse.Txn.builder()
                        .transactionId(t.getTransactionId())
                        .type(t.getType())
                        .amount(t.getAmount())
                        .currency(t.getCurrency())
                        .eventTimestamp(t.getEventTimestamp())
                        .appliedAt(t.getAppliedAt())
                        .build())
                .toList();
        return AccountDetailsResponse.builder()
                .accountId(acc.getId())
                .currency(acc.getCurrency())
                .balance(balance(accountId).balance())
                .createdAt(acc.getCreatedAt())
                .updatedAt(acc.getUpdatedAt())
                .recentTransactions(list)
                .build();
    }
}
