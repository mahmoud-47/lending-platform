package com.lendingplatform.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lendingplatform.notification.channel.ChannelDispatcherRegistry;
import com.lendingplatform.notification.channel.NotificationChannelDispatcher;
import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationRule;
import com.lendingplatform.notification.domain.NotificationTemplate;
import com.lendingplatform.notification.domain.RiskBand;
import com.lendingplatform.notification.dto.NotificationRuleRequest;
import com.lendingplatform.notification.dto.NotificationRuleResponse;
import com.lendingplatform.notification.messaging.LoanEventMessage;
import com.lendingplatform.notification.messaging.LoanEventType;
import com.lendingplatform.notification.repository.NotificationRuleRepository;
import com.lendingplatform.notification.repository.NotificationTemplateRepository;
import com.lendingplatform.notification.service.NotificationService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Real Spring Boot integration test proving that risk-band-targeted notification rules work
 * end-to-end against a real Postgres database (with the real Flyway-applied schema, real Hibernate
 * @Enumerated(EnumType.STRING) mapping for {@link RiskBand}) and real rule-matching logic in
 * NotificationServiceImpl, instead of only Mockito-mocked repositories/services.
 *
 * <p>A live RabbitMQ container is also started purely so the Spring context (which contains
 * {@code LoanEventListener}'s {@code @RabbitListener}) can boot successfully.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class NotificationRuleRiskBandIntegrationTest {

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
    private NotificationRuleRepository notificationRuleRepository;

    @Autowired
    private NotificationTemplateRepository notificationTemplateRepository;

    @Autowired
    private NotificationService notificationService;

    @MockBean
    private ChannelDispatcherRegistry channelDispatcherRegistry;

    @Test
    void create_ruleWithHighRiskBand_persistsAndRoundTripsCorrectlyThroughRealDatabase() throws Exception {
        NotificationRuleRequest request =
                new NotificationRuleRequest(NotificationEventType.LOAN_WRITTEN_OFF, NotificationChannel.EMAIL, null, RiskBand.HIGH);

        String responseJson = mockMvc.perform(post("/api/v1/notification-rules")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.riskBand").value("HIGH"))
                .andExpect(jsonPath("$.eventType").value("LOAN_WRITTEN_OFF"))
                .andExpect(jsonPath("$.channel").value("EMAIL"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        NotificationRuleResponse response = objectMapper.readValue(responseJson, NotificationRuleResponse.class);
        assertThat(response.riskBand()).isEqualTo(RiskBand.HIGH);

        // Independent, real query against the real database - proves the @Enumerated(EnumType.STRING)
        // mapping round-trips correctly through actual Postgres storage, not just through the mocked
        // service/repository layer used by the rest of the test suite.
        NotificationRule persisted = notificationRuleRepository
                .findById(response.id())
                .orElseThrow(() -> new AssertionError("rule not found in database: " + response.id()));
        assertThat(persisted.getRiskBand()).isEqualTo(RiskBand.HIGH);
        assertThat(persisted.getEventType()).isEqualTo(NotificationEventType.LOAN_WRITTEN_OFF);
        assertThat(persisted.getChannel()).isEqualTo(NotificationChannel.EMAIL);
    }

    @Test
    void create_ruleWithNullRiskBand_matchesAnyRiskBand() throws Exception {
        // LOAN_CREATED/PUSH has no seed template or seed rule (see V2/V4 migrations), so it gives an
        // isolated combination unaffected by pre-existing seed data. An active template is required or
        // NotificationServiceImpl.processRule bails out before ever reaching the dispatcher.
        notificationTemplateRepository.save(new NotificationTemplate(
                NotificationEventType.LOAN_CREATED,
                NotificationChannel.PUSH,
                "Your loan is ready",
                "Loan {{loanRef}} has been created."));

        NotificationChannelDispatcher pushDispatcher = mock(NotificationChannelDispatcher.class);
        when(channelDispatcherRegistry.get(NotificationChannel.PUSH)).thenReturn(pushDispatcher);

        // Rule with no riskBand specified -> null -> should match customers of any risk band.
        NotificationRuleRequest anyBandRuleRequest =
                new NotificationRuleRequest(NotificationEventType.LOAN_CREATED, NotificationChannel.PUSH, null, null);
        String anyBandJson = mockMvc.perform(post("/api/v1/notification-rules")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(anyBandRuleRequest)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        NotificationRuleResponse anyBandRule = objectMapper.readValue(anyBandJson, NotificationRuleResponse.class);
        assertThat(anyBandRule.riskBand()).isNull();

        // Separate HIGH-only rule, same event type/channel, should only match HIGH-risk events.
        NotificationRuleRequest highOnlyRuleRequest = new NotificationRuleRequest(
                NotificationEventType.LOAN_CREATED, NotificationChannel.PUSH, null, RiskBand.HIGH);
        mockMvc.perform(post("/api/v1/notification-rules")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(highOnlyRuleRequest)))
                .andExpect(status().isCreated());

        // Sanity-check both rules are really sitting in the real DB before exercising the matching logic.
        assertThat(notificationRuleRepository.findById(anyBandRule.id())).isPresent();

        LoanEventMessage lowRiskEvent = loanCreatedEvent(RiskBand.LOW);
        LoanEventMessage highRiskEvent = loanCreatedEvent(RiskBand.HIGH);

        // LOW-risk event: only the null-riskBand rule should match and dispatch.
        notificationService.processEvent(lowRiskEvent);
        verify(pushDispatcher, times(1)).dispatch(any());

        // HIGH-risk event: BOTH the null-riskBand rule (matches any band) and the HIGH-only rule
        // should match and dispatch, bringing the cumulative total to 3.
        notificationService.processEvent(highRiskEvent);
        verify(pushDispatcher, times(3)).dispatch(any());
    }

    private LoanEventMessage loanCreatedEvent(RiskBand customerRiskBand) {
        return new LoanEventMessage(
                LoanEventType.LOAN_CREATED,
                UUID.randomUUID(),
                "LN-" + UUID.randomUUID(),
                UUID.randomUUID(),
                "Test Customer",
                "customer@example.com",
                "+15551234567",
                null,
                "Test Product",
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(100),
                LocalDate.now().plusDays(30),
                Instant.now(),
                customerRiskBand);
    }
}
