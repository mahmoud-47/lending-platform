package com.lendingplatform.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lendingplatform.product.domain.BillingCycleType;
import com.lendingplatform.product.domain.ChargeMode;
import com.lendingplatform.product.domain.FeeType;
import com.lendingplatform.product.domain.LoanProduct;
import com.lendingplatform.product.domain.ProductFee;
import com.lendingplatform.product.domain.RepaymentStructure;
import com.lendingplatform.product.domain.TenureStructure;
import com.lendingplatform.product.domain.TenureType;
import com.lendingplatform.product.dto.LoanProductRequest;
import com.lendingplatform.product.dto.LoanProductResponse;
import com.lendingplatform.product.dto.ProductFeeRequest;
import com.lendingplatform.product.repository.LoanProductRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Real-database integration test proving product creation, retrieval, and pagination work
 * correctly against an actual Postgres instance (via Testcontainers) rather than mocks. Covers
 * behavior that a {@code @WebMvcTest} with a mocked service can never verify: JPA cascade
 * persistence of nested fees, and the real COUNT + LIMIT/OFFSET SQL executed by Spring Data's
 * pagination.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class LoanProductPersistenceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("eureka.client.enabled", () -> "false");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LoanProductRepository loanProductRepository;

    @BeforeEach
    void cleanDatabase() {
        // Ensures each test starts from a known, empty baseline regardless of the V2 demo seed
        // migration or data left behind by other tests sharing this Testcontainers instance.
        loanProductRepository.deleteAll();
    }

    private LoanProductRequest validRequest(String name) {
        return new LoanProductRequest(
                name,
                "30-day short-term loan, repaid in one lump sum",
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(5000),
                TenureType.DAYS,
                TenureStructure.FIXED,
                30,
                null,
                null,
                RepaymentStructure.LUMP_SUM,
                null,
                BillingCycleType.INDIVIDUAL,
                List.of(
                        new ProductFeeRequest(
                                FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(2.5), null, null,
                                null, null, null),
                        new ProductFeeRequest(
                                FeeType.DAILY_FEE, ChargeMode.FLAT, BigDecimal.valueOf(5), null, null, null, null,
                                null, null),
                        new ProductFeeRequest(
                                FeeType.LATE_FEE, ChargeMode.FLAT, BigDecimal.valueOf(50), null, 5, null, null, null,
                                null)));
    }

    private LoanProductResponse create(LoanProductRequest request) throws Exception {
        String json = mockMvc.perform(post("/api/v1/products")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(json, LoanProductResponse.class);
    }

    private LoanProductResponse getById(UUID id) throws Exception {
        String json = mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(json, LoanProductResponse.class);
    }

    private LoanProduct persistedProduct(String name) {
        LoanProduct product = new LoanProduct(
                name,
                "bulk fixture product",
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(10000),
                TenureType.MONTHS,
                TenureStructure.FIXED,
                12,
                null,
                null,
                RepaymentStructure.LUMP_SUM,
                null,
                BillingCycleType.INDIVIDUAL);
        product.addFee(new ProductFee(FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(1.5), null));
        return product;
    }

    @Test
    void create_persistsProductAndIsRetrievableById() throws Exception {
        String name = "QuickLoan30D-" + UUID.randomUUID();
        LoanProductRequest request = validRequest(name);

        LoanProductResponse created = create(request);
        assertThat(created.id()).isNotNull();

        LoanProductResponse fetched = getById(created.id());

        assertThat(fetched.id()).isEqualTo(created.id());
        assertThat(fetched.name()).isEqualTo(name);
        assertThat(fetched.description()).isEqualTo(request.description());
        assertThat(fetched.minAmount()).isEqualByComparingTo(request.minAmount());
        assertThat(fetched.maxAmount()).isEqualByComparingTo(request.maxAmount());
        assertThat(fetched.tenureType()).isEqualTo(request.tenureType());
        assertThat(fetched.tenureStructure()).isEqualTo(request.tenureStructure());
        assertThat(fetched.tenureValue()).isEqualTo(request.tenureValue());
        assertThat(fetched.minTenure()).isNull();
        assertThat(fetched.maxTenure()).isNull();
        assertThat(fetched.repaymentStructure()).isEqualTo(request.repaymentStructure());
        assertThat(fetched.installmentCount()).isNull();
        assertThat(fetched.billingCycleType()).isEqualTo(request.billingCycleType());
        assertThat(fetched.active()).isTrue();
        assertThat(fetched.createdAt()).isNotNull();

        // Proves the @OneToMany cascade mapping actually persisted the nested fees.
        assertThat(fetched.fees()).hasSize(3);
        Set<FeeType> persistedFeeTypes = fetched.fees().stream()
                .map(fee -> fee.feeType())
                .collect(Collectors.toSet());
        assertThat(persistedFeeTypes).containsExactlyInAnyOrder(FeeType.SERVICE_FEE, FeeType.DAILY_FEE, FeeType.LATE_FEE);

        fetched.fees().forEach(fee -> {
            assertThat(fee.id()).isNotNull();
            if (fee.feeType() == FeeType.SERVICE_FEE) {
                assertThat(fee.chargeMode()).isEqualTo(ChargeMode.PERCENTAGE);
                assertThat(fee.rate()).isEqualByComparingTo(BigDecimal.valueOf(2.5));
                assertThat(fee.amount()).isNull();
            } else if (fee.feeType() == FeeType.DAILY_FEE) {
                assertThat(fee.chargeMode()).isEqualTo(ChargeMode.FLAT);
                assertThat(fee.amount()).isEqualByComparingTo(BigDecimal.valueOf(5));
                assertThat(fee.daysAfterDue()).isNull();
            } else {
                assertThat(fee.chargeMode()).isEqualTo(ChargeMode.FLAT);
                assertThat(fee.amount()).isEqualByComparingTo(BigDecimal.valueOf(50));
                assertThat(fee.daysAfterDue()).isEqualTo(5);
            }
        });
    }

    @Test
    void list_withMoreItemsThanPageSize_returnsCorrectPageMetadata() throws Exception {
        int totalProducts = 25;
        int pageSize = 10;
        List<LoanProduct> products = new ArrayList<>();
        for (int i = 0; i < totalProducts; i++) {
            products.add(persistedProduct("PagedProduct-" + i + "-" + UUID.randomUUID()));
        }
        loanProductRepository.saveAll(products);

        String pageZeroJson = mockMvc.perform(get("/api/v1/products")
                        .param("activeOnly", "false")
                        .param("page", "0")
                        .param("size", String.valueOf(pageSize)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(pageSize)))
                .andExpect(jsonPath("$.totalElements", org.hamcrest.Matchers.is(totalProducts)))
                .andExpect(jsonPath("$.totalPages", org.hamcrest.Matchers.is(3)))
                .andExpect(jsonPath("$.first", org.hamcrest.Matchers.is(true)))
                .andExpect(jsonPath("$.last", org.hamcrest.Matchers.is(false)))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String pageTwoJson = mockMvc.perform(get("/api/v1/products")
                        .param("activeOnly", "false")
                        .param("page", "2")
                        .param("size", String.valueOf(pageSize)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.totalElements", org.hamcrest.Matchers.is(totalProducts)))
                .andExpect(jsonPath("$.totalPages", org.hamcrest.Matchers.is(3)))
                .andExpect(jsonPath("$.last", org.hamcrest.Matchers.is(true)))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Set<String> pageZeroIds = extractIds(pageZeroJson);
        Set<String> pageTwoIds = extractIds(pageTwoJson);
        assertThat(pageZeroIds).hasSize(pageSize);
        assertThat(pageTwoIds).hasSize(5);
        assertThat(pageZeroIds).doesNotContainAnyElementsOf(pageTwoIds);
    }

    @SuppressWarnings("unchecked")
    private Set<String> extractIds(String pageJson) throws Exception {
        java.util.Map<String, Object> page = objectMapper.readValue(pageJson, java.util.Map.class);
        List<java.util.Map<String, Object>> content = (List<java.util.Map<String, Object>>) page.get("content");
        return content.stream().map(item -> (String) item.get("id")).collect(Collectors.toSet());
    }

    @Test
    void list_activeOnlyFalse_includesDeactivatedProducts() throws Exception {
        String name = "DeactivatedProduct-" + UUID.randomUUID();
        LoanProductResponse created = create(validRequest(name));

        mockMvc.perform(delete("/api/v1/products/{id}", created.id()).header("X-User-Role", "ADMIN"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/products").param("activeOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", org.hamcrest.Matchers.is(0)))
                .andExpect(jsonPath("$.content", hasSize(0)));

        mockMvc.perform(get("/api/v1/products").param("activeOnly", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", org.hamcrest.Matchers.is(created.id().toString())))
                .andExpect(jsonPath("$.content[0].active", org.hamcrest.Matchers.is(false)));
    }
}
