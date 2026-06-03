package com.leger.accountservice.api.controller;

import com.leger.accountservice.api.dto.AccountDetailsResponse;
import com.leger.accountservice.api.dto.BalanceResponse;
import com.leger.accountservice.api.dto.TransactionRequest;
import com.leger.accountservice.api.dto.TransactionResponse;
import com.leger.accountservice.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AccountController {

    private AccountService service;

    @PostMapping("/accounts/{accountId}/transactions")
    public ResponseEntity<TransactionResponse> postTxn(
            @PathVariable String accountId,
            @Valid @RequestBody TransactionRequest req) {
        return ResponseEntity.ok(service.apply(accountId, req));
    }

    @GetMapping("/accounts/{accountId}/balance")
    public ResponseEntity<BalanceResponse> getBalance(@PathVariable String accountId) {
        return ResponseEntity.ok(service.balance(accountId));
    }

    @GetMapping("/accounts/{accountId}")
    public ResponseEntity<AccountDetailsResponse> getDetails(@PathVariable String accountId) {
        return ResponseEntity.ok(service.details(accountId));
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}