package com.leger.accountservice.api.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Builder
public record TransactionRequest(
        @NotBlank String transactionId,
        @NotBlank String type,
        @NotNull @DecimalMin("0.00") BigDecimal amount,
        @NotBlank String currency,
        @NotNull OffsetDateTime eventTimestamp,
        @NotBlank String idempotencyKey
) {}