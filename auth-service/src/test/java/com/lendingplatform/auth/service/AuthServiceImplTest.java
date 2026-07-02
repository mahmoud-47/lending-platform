package com.lendingplatform.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.auth.client.CustomerServiceClient;
import com.lendingplatform.auth.domain.Role;
import com.lendingplatform.auth.domain.User;
import com.lendingplatform.auth.dto.AuthResponse;
import com.lendingplatform.auth.dto.CompleteProfileRequest;
import com.lendingplatform.auth.dto.CustomerResponse;
import com.lendingplatform.auth.dto.LoginRequest;
import com.lendingplatform.auth.dto.RegisterRequest;
import com.lendingplatform.auth.exception.BusinessRuleException;
import com.lendingplatform.auth.exception.InvalidCredentialsException;
import com.lendingplatform.auth.exception.ResourceNotFoundException;
import com.lendingplatform.auth.repository.UserRepository;
import com.lendingplatform.auth.security.JwtTokenProvider;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private CustomerServiceClient customerServiceClient;

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(userRepository, passwordEncoder, jwtTokenProvider, customerServiceClient);
    }

    @Test
    void register_createsUserAndIssuesToken() {
        RegisterRequest request = new RegisterRequest("amara", "password123");
        when(userRepository.existsByUsername("amara")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(jwtTokenProvider.issueToken(any(), any(), any())).thenReturn("token123");

        AuthResponse response = authService.register(request);

        assertThat(response.token()).isEqualTo("token123");
        assertThat(response.role()).isEqualTo(Role.CUSTOMER);
        assertThat(response.customerId()).isNull();
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_alwaysCreatesCustomerRoleRegardlessOfAnyOtherInput() {
        // RegisterRequest deliberately has no role field, so this proves self-registration can
        // never produce an ADMIN account - there is no server-side path for a caller to escalate.
        when(userRepository.existsByUsername("newperson")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(jwtTokenProvider.issueToken(any(), eq(Role.CUSTOMER), any())).thenReturn("token123");

        AuthResponse response = authService.register(new RegisterRequest("newperson", "password123"));

        assertThat(response.role()).isEqualTo(Role.CUSTOMER);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getRole()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void register_rejectsDuplicateUsername() {
        when(userRepository.existsByUsername("amara")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("amara", "password123")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void login_succeedsWithCorrectPassword() {
        User user = new User("amara", "hashed", Role.CUSTOMER);
        when(userRepository.findByUsername("amara")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashed")).thenReturn(true);
        when(jwtTokenProvider.issueToken(any(), any(), any())).thenReturn("token123");

        AuthResponse response = authService.login(new LoginRequest("amara", "password123"));

        assertThat(response.token()).isEqualTo("token123");
    }

    @Test
    void login_rejectsUnknownUsername() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("ghost", "password123")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_rejectsWrongPassword() {
        User user = new User("amara", "hashed", Role.CUSTOMER);
        when(userRepository.findByUsername("amara")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("amara", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void completeProfile_linksNewCustomerAndReissuesToken() {
        User user = new User("amara", "hashed", Role.CUSTOMER);
        UUID newCustomerId = UUID.randomUUID();
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(customerServiceClient.createCustomer(any(), any())).thenReturn(new CustomerResponse(newCustomerId));
        when(jwtTokenProvider.issueToken(any(), any(), any())).thenReturn("token456");

        CompleteProfileRequest request = new CompleteProfileRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar");

        AuthResponse response = authService.completeProfile(user.getId(), request, null);

        assertThat(response.token()).isEqualTo("token456");
        assertThat(response.customerId()).isEqualTo(newCustomerId);
        assertThat(user.getCustomerId()).isEqualTo(newCustomerId);
    }

    @Test
    void completeProfile_passesIdempotencyKeyThroughToCustomerServiceClient() {
        User user = new User("amara", "hashed", Role.CUSTOMER);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(customerServiceClient.createCustomer(any(), eq("retry-key-123")))
                .thenReturn(new CustomerResponse(UUID.randomUUID()));
        when(jwtTokenProvider.issueToken(any(), any(), any())).thenReturn("token456");

        CompleteProfileRequest request = new CompleteProfileRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar");

        authService.completeProfile(user.getId(), request, "retry-key-123");

        verify(customerServiceClient).createCustomer(any(), eq("retry-key-123"));
    }

    @Test
    void completeProfile_rejectsAdminRole() {
        User admin = new User("staff", "hashed", Role.ADMIN);
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));

        CompleteProfileRequest request = new CompleteProfileRequest(
                "A", "B", "a@example.com", "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar");

        assertThatThrownBy(() -> authService.completeProfile(admin.getId(), request, null))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void completeProfile_rejectsWhenAlreadyLinked() {
        User user = new User("amara", "hashed", Role.CUSTOMER);
        user.setCustomerId(UUID.randomUUID());
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        CompleteProfileRequest request = new CompleteProfileRequest(
                "A", "B", "a@example.com", "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar");

        assertThatThrownBy(() -> authService.completeProfile(user.getId(), request, null))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void completeProfile_rejectsUnknownUser() {
        UUID unknownId = UUID.randomUUID();
        when(userRepository.findById(unknownId)).thenReturn(Optional.empty());

        CompleteProfileRequest request = new CompleteProfileRequest(
                "A", "B", "a@example.com", "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar");

        assertThatThrownBy(() -> authService.completeProfile(unknownId, request, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
