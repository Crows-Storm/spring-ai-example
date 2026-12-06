package com.crow.example.common.decorator;

public record ChatRequest(
        String model,

        String userPrompt,

        String sessionID
) {
}