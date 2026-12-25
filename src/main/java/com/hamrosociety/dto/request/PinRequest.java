package com.hamrosociety.dto.request;

import jakarta.validation.constraints.NotNull;

public record PinRequest(@NotNull(message = "Pinned is required") Boolean pinned) {
}
