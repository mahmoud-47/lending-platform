package com.lendingplatform.auth.dto;

import com.lendingplatform.auth.domain.Role;
import java.util.UUID;

public record AuthResponse(String token, Role role, UUID customerId) {
}
