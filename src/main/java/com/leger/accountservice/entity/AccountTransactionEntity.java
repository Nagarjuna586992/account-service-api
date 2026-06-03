package com.leger.accountservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "accounttransactions",
        uniqueConstraints = @UniqueConstraint(name = "uktxnidempotency", columnNames = "idempotencyKey"),
        indexes = @Index(name = "ixtxnaccounttime", columnList = "accountId,eventTimestamp"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccountTransactionEntity {

    @Id
    private String transactionId; // equals eventId

    @Column(nullable = false)
    private String accountId;

    @Column(nullable = false, length = 10)
    private String type; // CREDIT/DEBIT

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private OffsetDateTime eventTimestamp;

    @Column(nullable = false)
    private String idempotencyKey;

    private OffsetDateTime appliedAt;
}
