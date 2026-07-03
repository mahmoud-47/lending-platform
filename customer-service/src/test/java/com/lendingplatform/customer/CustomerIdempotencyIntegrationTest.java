package com.lendingplatform.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lendingplatform.customer.domain.Customer;
import com.lendingplatform.customer.domain.IdempotencyKey;
import com.lendingplatform.customer.dto.CustomerRequest;
import com.lendingplatform.customer.dto.CustomerResponse;
import com.lendingplatform.customer.repository.CustomerRepository;
import com.lendingplatform.customer.repository.IdempotencyKeyRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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
 * Proves the idempotency dedupe mechanism in {@code CustomerServiceImpl.create} works against a
 * real Postgres database with real unique-constraint/foreign-key enforcement, rather than the
 * Mockito-mocked repositories used elsewhere. A RabbitMQ container is also started purely so the
 * {@code @RabbitListener} in this module has a live broker to connect to at context startup - no
 * messages are published or consumed by these tests.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class CustomerIdempotencyIntegrationTest {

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
    private CustomerRepository customerRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    private CustomerRequest sampleRequest(String email, String phone, String nationalId) {
        return new CustomerRequest(
                "Amara", "Diallo", email, phone, nationalId,
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(10000));
    }

    private CustomerResponse postCustomer(CustomerRequest request, String idempotencyKey) throws Exception {
        var requestBuilder = post("/api/v1/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request));
        if (idempotencyKey != null) {
            requestBuilder = requestBuilder.header("Idempotency-Key", idempotencyKey);
        }
        MvcResult result = mockMvc.perform(requestBuilder)
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), CustomerResponse.class);
    }

    @Test
    void create_firstCallWithIdempotencyKey_persistsCustomerAndDedupeRow() throws Exception {
        String idempotencyKey = "idem-key-" + UUID.randomUUID();
        CustomerRequest request = sampleRequest(
                "first.call@example.com", "+221711110001", "NID-TEST-FIRST");

        CustomerResponse response = postCustomer(request, idempotencyKey);

        List<Customer> matchingCustomers = customerRepository.findAll().stream()
                .filter(c -> c.getEmail().equals("first.call@example.com"))
                .toList();
        assertThat(matchingCustomers).hasSize(1);
        assertThat(matchingCustomers.get(0).getId()).isEqualTo(response.id());

        Optional<IdempotencyKey> keyRow = idempotencyKeyRepository.findById(idempotencyKey);
        assertThat(keyRow).isPresent();
        assertThat(keyRow.get().getCustomerId()).isEqualTo(response.id());

        List<IdempotencyKey> allKeyRows = idempotencyKeyRepository.findAll().stream()
                .filter(k -> k.getKey().equals(idempotencyKey))
                .toList();
        assertThat(allKeyRows).hasSize(1);
    }

    @Test
    void create_repeatedCallWithSameIdempotencyKey_returnsOriginalCustomerWithoutDuplicating() throws Exception {
        String idempotencyKey = "idem-key-" + UUID.randomUUID();
        CustomerRequest firstRequest = sampleRequest(
                "repeat.call@example.com", "+221711110002", "NID-TEST-REPEAT");

        CustomerResponse firstResponse = postCustomer(firstRequest, idempotencyKey);
        long countAfterFirstCall = customerRepository.count();

        // Second call reuses the same Idempotency-Key but carries a different body - the service
        // must short-circuit on the key alone and return the original customer unchanged,
        // without ever touching the uniqueness checks or persisting a second row.
        CustomerRequest secondRequest = sampleRequest(
                "different.email@example.com", "+221711110099", "NID-TEST-DIFFERENT");

        CustomerResponse secondResponse = postCustomer(secondRequest, idempotencyKey);

        assertThat(secondResponse.id()).isEqualTo(firstResponse.id());
        assertThat(secondResponse.email()).isEqualTo(firstResponse.email());

        long countAfterSecondCall = customerRepository.count();
        assertThat(countAfterSecondCall).isEqualTo(countAfterFirstCall);

        List<Customer> matchingCustomers = customerRepository.findAll().stream()
                .filter(c -> c.getId().equals(firstResponse.id()))
                .toList();
        assertThat(matchingCustomers).hasSize(1);

        assertThat(customerRepository.existsByEmail("different.email@example.com")).isFalse();
    }

    @Test
    void create_concurrentRequestsWithSameIdempotencyKey_resultInExactlyOneCustomerRow() throws Exception {
        String idempotencyKey = "idem-key-concurrent-" + UUID.randomUUID();
        CustomerRequest request = sampleRequest(
                "concurrent.call@example.com", "+221711110005", "NID-TEST-CONCURRENT");

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);
        java.util.concurrent.Callable<CustomerResponse> raceToCreate = () -> {
            readyLatch.countDown();
            startLatch.await();
            return postCustomer(request, idempotencyKey);
        };

        try {
            Future<CustomerResponse> firstCall = executor.submit(raceToCreate);
            Future<CustomerResponse> secondCall = executor.submit(raceToCreate);
            readyLatch.await();
            startLatch.countDown();

            CustomerResponse firstResponse = firstCall.get(15, TimeUnit.SECONDS);
            CustomerResponse secondResponse = secondCall.get(15, TimeUnit.SECONDS);

            // Both concurrent callers must see the SAME customer - one of them lost the race on
            // the idempotency_keys primary key, and CustomerServiceImpl.create resolves that by
            // rolling back and returning whichever row actually won, instead of surfacing the
            // raw unique-constraint violation as a 500.
            assertThat(firstResponse.id()).isEqualTo(secondResponse.id());

            List<Customer> matchingCustomers = customerRepository.findAll().stream()
                    .filter(c -> c.getEmail().equals("concurrent.call@example.com"))
                    .toList();
            assertThat(matchingCustomers).hasSize(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void create_withoutIdempotencyKey_stillWorksAndCreatesDistinctCustomersOnEachCall() throws Exception {
        CustomerRequest firstRequest = sampleRequest(
                "no.key.first@example.com", "+221711110003", "NID-TEST-NOKEY-1");
        CustomerRequest secondRequest = sampleRequest(
                "no.key.second@example.com", "+221711110004", "NID-TEST-NOKEY-2");

        CustomerResponse firstResponse = postCustomer(firstRequest, null);
        CustomerResponse secondResponse = postCustomer(secondRequest, null);

        assertThat(firstResponse.id()).isNotEqualTo(secondResponse.id());
        assertThat(customerRepository.findByEmail("no.key.first@example.com")).isPresent();
        assertThat(customerRepository.findByEmail("no.key.second@example.com")).isPresent();

        List<Customer> matchingCustomers = customerRepository.findAll().stream()
                .filter(c -> c.getId().equals(firstResponse.id()) || c.getId().equals(secondResponse.id()))
                .toList();
        assertThat(matchingCustomers).hasSize(2);
    }
}
