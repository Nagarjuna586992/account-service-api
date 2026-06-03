package com.leger.accountservice.api.dto;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Builder
public record BalanceResponse(String accountId, BigDecimal balance, String currency, OffsetDateTime asOf) {}
