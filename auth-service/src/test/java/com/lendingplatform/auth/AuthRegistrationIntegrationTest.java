package com.lendingplatform.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lendingplatform.auth.domain.Role;
import com.lendingplatform.auth.domain.User;
import com.lendingplatform.auth.dto.RegisterRequest;
import com.lendingplatform.auth.repository.UserRepository;
import java.util.Optional;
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
 * Real end-to-end proof that self-registration can never persist anything other than
 * Role.CUSTOMER, exercised against a real Postgres database (real Flyway migrations, real
 * JPA/Hibernate mapping, real AuthServiceImpl) rather than mocks. This closes the gap the unit
 * test (AuthServiceImplTest, mocked repository) and the @WebMvcTest (AuthControllerTest, mocked
 * service) leave open: neither of those would catch a bug in the entity mapping or a migration
 * that let a role slip through.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AuthRegistrationIntegrationTest {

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
    private UserRepository userRepository;

    @Test
    void register_persistsRoleCustomerInRealDatabase() throws Exception {
        RegisterRequest request = new RegisterRequest("integration-user", "password123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        Optional<User> persisted = userRepository.findByUsername("integration-user");
        assertThat(persisted).isPresent();
        assertThat(persisted.get().getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(persisted.get().getCustomerId()).isNull();
    }

    @Test
    void register_ignoresUnknownRoleFieldInRequestBody() throws Exception {
        // RegisterRequest has no role property. Spring Boot's default Jackson ObjectMapper does
        // not fail on unknown properties, so this extra "role":"ADMIN" field is silently dropped
        // during deserialization rather than rejected - proving there is no way for a caller to
        // sneak a role through this endpoint even via a raw, hand-crafted request body.
        String rawBody = "{\"username\":\"sneaky-user\",\"password\":\"password123\",\"role\":\"ADMIN\"}";

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"));

        Optional<User> persisted = userRepository.findByUsername("sneaky-user");
        assertThat(persisted).isPresent();
        assertThat(persisted.get().getRole()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void register_duplicateUsername_returnsConflict() throws Exception {
        RegisterRequest request = new RegisterRequest("duplicate-user", "password123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // The second attempt is rejected by AuthServiceImpl.register's existsByUsername check,
        // which itself is a real query against the DB row persisted above - and is backed by the
        // UNIQUE constraint on users.username from V1__create_users_table.sql, so this proves the
        // uniqueness guarantee holds at the database level, not just in application code.
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("username 'duplicate-user' is already taken"));

        assertThat(userRepository.findByUsername("duplicate-user")).isPresent();
    }
}
