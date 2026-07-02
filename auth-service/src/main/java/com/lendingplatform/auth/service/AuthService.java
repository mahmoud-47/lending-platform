package com.lendingplatform.auth.service;

import com.lendingplatform.auth.dto.AuthResponse;
import com.lendingplatform.auth.dto.CompleteProfileRequest;
import com.lendingplatform.auth.dto.LoginRequest;
import com.lendingplatform.auth.dto.RegisterRequest;
import java.util.UUID;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse completeProfile(UUID userId, CompleteProfileRequest request, String idempotencyKey);
}
