package com.lendingplatform.customer.dto;

import com.lendingplatform.customer.domain.CustomerStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull CustomerStatus status) {
}
