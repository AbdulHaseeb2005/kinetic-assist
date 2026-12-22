package com.kineticassist.backend.dto.admin;

import jakarta.validation.constraints.NotNull;

public record AssignProviderRequest(@NotNull Long providerId) {
}
