package com.leger.accountservice.api.dto;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;


@Builder
public record AccountDetailsResponse(
        String accountId, String currency, BigDecimal balance,
        OffsetDateTime createdAt, OffsetDateTime updatedAt,
        List<Txn> recentTransactions
) {
    @Builder
    public record Txn(String transactionId, String type, BigDecimal amount, String currency, OffsetDateTime eventTimestamp, OffsetDateTime appliedAt) {}
}