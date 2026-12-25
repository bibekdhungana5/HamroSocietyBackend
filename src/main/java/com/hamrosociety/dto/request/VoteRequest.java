package com.hamrosociety.dto.request;

import com.hamrosociety.enums.VoteChoice;
import jakarta.validation.constraints.NotNull;

public record VoteRequest(@NotNull(message = "Choice is required") VoteChoice choice) {
}
