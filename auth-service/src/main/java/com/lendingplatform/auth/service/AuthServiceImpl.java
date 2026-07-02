package com.lendingplatform.auth.service;

import com.lendingplatform.auth.client.CustomerServiceClient;
import com.lendingplatform.auth.domain.Role;
import com.lendingplatform.auth.domain.User;
import com.lendingplatform.auth.dto.AuthResponse;
import com.lendingplatform.auth.dto.CompleteProfileRequest;
import com.lendingplatform.auth.dto.CreateCustomerRequest;
import com.lendingplatform.auth.dto.CustomerResponse;
import com.lendingplatform.auth.dto.LoginRequest;
import com.lendingplatform.auth.dto.RegisterRequest;
import com.lendingplatform.auth.exception.BusinessRuleException;
import com.lendingplatform.auth.exception.InvalidCredentialsException;
import com.lendingplatform.auth.exception.ResourceNotFoundException;
import com.lendingplatform.auth.repository.UserRepository;
import com.lendingplatform.auth.security.JwtTokenProvider;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final CustomerServiceClient customerServiceClient;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            CustomerServiceClient customerServiceClient) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.customerServiceClient = customerServiceClient;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessRuleException("username '" + request.username() + "' is already taken");
        }

        User user = new User(request.username(), passwordEncoder.encode(request.password()), Role.CUSTOMER);
        userRepository.save(user);

        return toAuthResponse(user);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new InvalidCredentialsException("invalid username or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("invalid username or password");
        }

        return toAuthResponse(user);
    }

    @Override
    @Transactional
    public AuthResponse completeProfile(UUID userId, CompleteProfileRequest request, String idempotencyKey) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("user " + userId + " not found"));

        if (user.getRole() != Role.CUSTOMER) {
            throw new BusinessRuleException("only CUSTOMER accounts can complete a customer profile");
        }
        if (user.hasCustomerProfile()) {
            throw new BusinessRuleException("this account already has a linked customer profile");
        }

        CustomerResponse customer = customerServiceClient.createCustomer(
                new CreateCustomerRequest(
                        request.firstName(),
                        request.lastName(),
                        request.email(),
                        request.phone(),
                        request.nationalId(),
                        request.dateOfBirth(),
                        request.address()),
                idempotencyKey);

        user.setCustomerId(customer.id());
        userRepository.save(user);

        return toAuthResponse(user);
    }

    private AuthResponse toAuthResponse(User user) {
        String token = jwtTokenProvider.issueToken(user.getId(), user.getRole(), user.getCustomerId());
        return new AuthResponse(token, user.getRole(), user.getCustomerId());
    }
}
