package com.crow.example.domain.chat;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.springframework.ai.chat.model.ChatResponse;

import java.util.List;

public record PausedState(
        String pauseId,
        String sessionId,
        String model,
        ChatResponse reply,
        List<String> allKeys       // ToolCallDecisions.toolCallKeys(...) the result
) {
}