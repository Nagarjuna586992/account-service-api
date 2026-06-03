package com.leger.accountservice;



import com.leger.accountservice.api.dto.TransactionRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AccountServiceIntegrationTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	ObjectMapper om;

	private static final String ACCOUNT = "ACC-1";

	@BeforeEach
	void setup() {
		// H2 is in-memory and auto-cleaned between runs by default when using separate JVM,
		// but if using @DirtiesContext is needed, you can add it at class level.
	}

	@Test
	@DisplayName("1) Create CREDIT transaction returns applied and updates balance")
	void createCreditTransaction() throws Exception {
		var req = TransactionRequest.builder()
				.transactionId("TX-100")
				.type("CREDIT")
				.amount(new BigDecimal("150.00"))
				.currency("INR")
				.eventTimestamp(OffsetDateTime.parse("2026-01-01T10:00:00Z"))
				.idempotencyKey("IDEMP-100")
				.build();

		mvc.perform(post("/accounts/{accountId}/transactions", ACCOUNT)
						.header("X-Trace-Id","trace-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(om.writeValueAsString(req)))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Trace-Id", not(emptyOrNullString())))
				.andExpect(jsonPath("$.status").value("applied"))
				.andExpect(jsonPath("$.newBalance").value(150.00));
	}


	@Test
	@DisplayName("3) Out-of-order events are stored by eventTimestamp; balance uses sum(CREDIT)-sum(DEBIT)")
	void outOfOrderEventsAndBalance() throws Exception {
		// New account ACC-2 isolates from prior tests
		var account = "ACC-2";

		var newer = TransactionRequest.builder()
				.transactionId("TX-N1")
				.type("CREDIT")
				.amount(new BigDecimal("200.00"))
				.currency("INR")
				.eventTimestamp(OffsetDateTime.parse("2026-01-02T10:00:00Z"))
				.idempotencyKey("IDEMP-N1")
				.build();

		var older = TransactionRequest.builder()
				.transactionId("TX-O1")
				.type("DEBIT")
				.amount(new BigDecimal("30.00"))
				.currency("INR")
				.eventTimestamp(OffsetDateTime.parse("2025-12-31T09:00:00Z"))
				.idempotencyKey("IDEMP-O1")
				.build();

		// Apply newer first
		mvc.perform(post("/accounts/{accountId}/transactions", account)
						.contentType(MediaType.APPLICATION_JSON)
						.content(om.writeValueAsString(newer)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("applied"))
				.andExpect(jsonPath("$.newBalance").value(200.00));

		// Then apply older event (out-of-order arrival)
		mvc.perform(post("/accounts/{accountId}/transactions", account)
						.contentType(MediaType.APPLICATION_JSON)
						.content(om.writeValueAsString(older)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("applied"))
				.andExpect(jsonPath("$.newBalance").value(170.00));

		// Balance must be sum(credits) - sum(debits) = 200 - 30 = 170
		mvc.perform(get("/accounts/{accountId}/balance", account))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.balance").value(170.00))
				.andExpect(jsonPath("$.currency").value("INR"));
	}

	@Test
	@DisplayName("4) Account details returns recent transactions ordered by eventTimestamp desc")
	void accountDetailsOrdering() throws Exception {
		var account = "ACC-3";

		var t1 = TransactionRequest.builder()
				.transactionId("T1")
				.type("CREDIT")
				.amount(new BigDecimal("10.00"))
				.currency("INR")
				.eventTimestamp(OffsetDateTime.parse("2026-01-01T10:00:00Z"))
				.idempotencyKey("I1")
				.build();
		var t2 = TransactionRequest.builder()
				.transactionId("T2")
				.type("DEBIT")
				.amount(new BigDecimal("3.00"))
				.currency("INR")
				.eventTimestamp(OffsetDateTime.parse("2026-01-03T10:00:00Z"))
				.idempotencyKey("I2")
				.build();
		var t3 = TransactionRequest.builder()
				.transactionId("T3")
				.type("CREDIT")
				.amount(new BigDecimal("7.00"))
				.currency("INR")
				.eventTimestamp(OffsetDateTime.parse("2026-01-02T10:00:00Z"))
				.idempotencyKey("I3")
				.build();

		mvc.perform(post("/accounts/{accountId}/transactions", account)
				.contentType(MediaType.APPLICATION_JSON)
				.content(om.writeValueAsString(t1))).andExpect(status().isOk());
		mvc.perform(post("/accounts/{accountId}/transactions", account)
				.contentType(MediaType.APPLICATION_JSON)
				.content(om.writeValueAsString(t2))).andExpect(status().isOk());
		mvc.perform(post("/accounts/{accountId}/transactions", account)
				.contentType(MediaType.APPLICATION_JSON)
				.content(om.writeValueAsString(t3))).andExpect(status().isOk());

		mvc.perform(get("/accounts/{accountId}", account))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.recentTransactions[0].transactionId").value("T2"))  // 2026-01-03
				.andExpect(jsonPath("$.recentTransactions[1].transactionId").value("T3"))  // 2026-01-02
				.andExpect(jsonPath("$.recentTransactions[2].transactionId").value("T1")); // 2026-01-01
	}

	@Test
	@DisplayName("5) Validation failure returns 400")
	void validationFailure() throws Exception {
		var badJson = """
      {"transactionId":"","type":"CREDIT","amount":-5,"currency":"INR","eventTimestamp":"2026-01-01T00:00:00Z","idempotencyKey":""}
    """;

		mvc.perform(post("/accounts/{accountId}/transactions", "ACC-4")
						.contentType(MediaType.APPLICATION_JSON)
						.content(badJson))
				.andExpect(status().isBadRequest());
	}

	@Test
	@DisplayName("6) Trace header is echoed by filter")
	void traceIdEcho() throws Exception {
		var req = TransactionRequest.builder()
				.transactionId("TX-TRACE")
				.type("CREDIT")
				.amount(new BigDecimal("1.00"))
				.currency("INR")
				.eventTimestamp(OffsetDateTime.parse("2026-01-01T10:00:00Z"))
				.idempotencyKey("IDEMP-TRACE")
				.build();

		mvc.perform(post("/accounts/{accountId}/transactions", "ACC-5")
						.header("X-Trace-Id","trace-test-123")
						.contentType(MediaType.APPLICATION_JSON)
						.content(om.writeValueAsString(req)))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Trace-Id", "trace-test-123"));
	}
}
