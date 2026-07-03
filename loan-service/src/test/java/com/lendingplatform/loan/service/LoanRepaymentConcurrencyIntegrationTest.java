package com.lendingplatform.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lendingplatform.loan.client.CustomerResponse;
import com.lendingplatform.loan.client.CustomerServiceClient;
import com.lendingplatform.loan.client.ProductResponse;
import com.lendingplatform.loan.client.ProductServiceClient;
import com.lendingplatform.loan.client.TenureStructure;
import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.RepaymentChannel;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.TenureType;
import com.lendingplatform.loan.dto.RepaymentRequest;
import com.lendingplatform.loan.repository.LoanRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Proves the Loan.version optimistic-locking fix (see Loan.java / V3__add_version_to_loans.sql)
 * against a real Postgres database and the real HTTP layer, rather than mocked repositories: two
 * concurrent repayments against the SAME loan race on that loan's version column, and the loser
 * must surface as a clean 409 (GlobalExceptionHandler.handleOptimisticLockingFailure) instead of a
 * raw 500 or - worse - a silently lost update. A RabbitMQ container is started purely so the
 * live LoanEventPublisher has a broker to connect to at context startup.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class LoanRepaymentConcurrencyIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Container
    static RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:3-management");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.rabbitmq.host", rabbit::getHost);
        registry.add("spring.rabbitmq.port", rabbit::getAmqpPort);
        registry.add("spring.rabbitmq.username", rabbit::getAdminUsername);
        registry.add("spring.rabbitmq.password", rabbit::getAdminPassword);
        registry.add("eureka.client.enabled", () -> "false");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LoanRepository loanRepository;

    @MockBean
    private ProductServiceClient productServiceClient;

    @MockBean
    private CustomerServiceClient customerServiceClient;

    private ProductResponse sampleProduct(UUID productId) {
        return new ProductResponse(
                productId, "QuickLoan30D", BigDecimal.valueOf(500), BigDecimal.valueOf(5000),
                TenureType.DAYS, TenureStructure.FIXED, 30, null, null,
                RepaymentStructure.LUMP_SUM, null, BillingCycleType.INDIVIDUAL, true, List.of());
    }

    private CustomerResponse sampleCustomer(UUID customerId) {
        return new CustomerResponse(
                customerId, "Amara", "Diallo", "amara@example.com", "+221700000000", "ACTIVE",
                BigDecimal.valueOf(10000), null, "LOW");
    }

    @Test
    void recordRepayment_twoConcurrentRepaymentsAgainstSameLoan_oneSucceedsAndOneGets409() throws Exception {
        Loan loan = new Loan(
                "LN-" + UUID.randomUUID().toString().substring(0, 8),
                UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000),
                RepaymentStructure.LUMP_SUM, BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30,
                Instant.now(), LocalDate.now().plusDays(30));
        loanRepository.saveAndFlush(loan);

        when(productServiceClient.getProduct(any())).thenReturn(sampleProduct(loan.getProductId()));
        when(customerServiceClient.getCustomer(any())).thenReturn(sampleCustomer(loan.getCustomerId()));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        Callable<MvcResult> firstCall = () -> {
            readyLatch.countDown();
            startLatch.await();
            return mockMvc.perform(post("/api/v1/loans/{id}/repayments", loan.getId())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new RepaymentRequest(
                                    BigDecimal.valueOf(100), "REF-A-" + UUID.randomUUID(), RepaymentChannel.CASH))))
                    .andReturn();
        };
        Callable<MvcResult> secondCall = () -> {
            readyLatch.countDown();
            startLatch.await();
            return mockMvc.perform(post("/api/v1/loans/{id}/repayments", loan.getId())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new RepaymentRequest(
                                    BigDecimal.valueOf(100), "REF-B-" + UUID.randomUUID(), RepaymentChannel.CASH))))
                    .andReturn();
        };

        try {
            Future<MvcResult> firstFuture = executor.submit(firstCall);
            Future<MvcResult> secondFuture = executor.submit(secondCall);
            readyLatch.await();
            startLatch.countDown();

            MvcResult firstResult = firstFuture.get(20, TimeUnit.SECONDS);
            MvcResult secondResult = secondFuture.get(20, TimeUnit.SECONDS);

            int firstStatus = firstResult.getResponse().getStatus();
            int secondStatus = secondResult.getResponse().getStatus();

            // Exactly one of the two racing repayments must win (200 OK); the other must lose the
            // optimistic-lock race and surface as a clean 409, never a raw 500. Without the
            // @Version field on Loan, both could silently "succeed" while one update is lost.
            assertThat(List.of(firstStatus, secondStatus)).containsExactlyInAnyOrder(200, 409);
        } finally {
            executor.shutdownNow();
        }
    }
}
