package com.leger.accountservice.repo;

import com.leger.accountservice.entity.AccountTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountTransactionRepository extends JpaRepository<AccountTransactionEntity, String> {
    Optional<AccountTransactionEntity> findByIdempotencyKey(String idempotencyKey);
    List<AccountTransactionEntity> findByAccountIdOrderByEventTimestampDesc(String accountId);
}