package com.lendingplatform.loan;

import com.lendingplatform.loan.client.CustomerServiceClient;
import com.lendingplatform.loan.client.ProductServiceClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;

/**
 * Shared Testcontainers scaffolding for real-infrastructure integration tests in this module.
 * Boots a real Postgres (Flyway-migrated, including the Quartz JDBC job store schema) and a real
 * RabbitMQ broker so the full Spring context - Hibernate, transactions, and LoanEventPublisher -
 * comes up exactly as it would in production. ProductServiceClient and CustomerServiceClient are
 * the only mocked collaborators, since they are Feign clients to other microservices that are out
 * of scope here.
 *
 * Containers are started once in a static initializer (the Testcontainers "singleton container"
 * pattern) rather than via @Container/@Testcontainers, deliberately: the @Container-managed
 * lifecycle stops the container after the first test class that uses it finishes, which breaks a
 * second test class extending this same base (its Spring context still points at the now-dead
 * container and every JPA call fails with "Connection refused"). Manual start with no matching
 * stop() call lets both integration test classes here share one already-migrated Postgres/
 * RabbitMQ pair; Testcontainers' Ryuk reaper cleans them up when the JVM exits.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    static final RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:3-management");

    static {
        postgres.start();
        rabbit.start();
    }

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

    @MockBean
    protected ProductServiceClient productServiceClient;

    @MockBean
    protected CustomerServiceClient customerServiceClient;
}
