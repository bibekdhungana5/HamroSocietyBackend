package com.hamrosociety.dto.response;

public record CheckResponse(NextStep nextStep, String maskedEmail) {

    public enum NextStep {
        CREATE_PASSWORD,
        ENTER_PASSWORD
    }
}
