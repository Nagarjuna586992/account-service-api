package com.leger.accountservice.api.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Builder
public record TransactionResponse(
        String transactionId,
        String accountId,
        BigDecimal newBalance,
        OffsetDateTime appliedAt,
        String status // applied | duplicate
) {}

