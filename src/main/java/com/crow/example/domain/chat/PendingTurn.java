package com.crow.example.domain.chat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The pending the Value Object
 */
@Getter
@Builder
@AllArgsConstructor
public class PendingTurn implements Serializable {

    private final String pauseId;   // 2d93f12e-3d91-4b81-8fc7-e89c140e4a84
    private final String sessionId; // 509a6cf8-8524-454c-a9ef-2956f9cc0006
    private final String model;     // deepseek-flash

    /**
     * postman script
     * let clientId = pm.environment.get("X-Client-ID");
     *
     * if (!clientId) {
     *     clientId = 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
     *         var r = Math.random() * 16 | 0, v = c == 'x' ? r : (r & 0x3 | 0x8);
     *         return v.toString(16);
     *     });
     *
     *     pm.environment.set("X-Client-ID", clientId);
     *     console.log("Generated new X-Client-ID: " + clientId);
     * } else {
     *     console.log("Using existing X-Client-ID: " + clientId);
     * }
     *
     * pm.request.headers.upsert({
     *     key: 'X-Client-ID',
     *     value: clientId
     * });
     */
    private final String clientId;  // Unique Client Identifier

    /**
     * Project-level path; '/' represents the project's root directory.
     *
     * e.g.: / = Actual Directory: /Users/username/project/spring-ai-example
     * The actual directory structure exists only on the client side; for example, the server treats '/' as the project root directory.
     */
    private final String virtualRoot;

    private final List<PendingCallView> calls;

    private final List<String> toolNames;

    private final Instant createdAt;
    private final Instant expiresAt;

    /** 一次性消费标记，防止同一 pauseId 被重复恢复 */
    @Builder.Default
    private final AtomicBoolean consumed = new AtomicBoolean(false);

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }

    @Data
    @AllArgsConstructor
    public static class PendingCallView implements Serializable {
        private String id; // The call id, e.g.: call_00_ET_HjcpkFGy2oDfrnNYE0FQ3786
        private String toolName;
        private String type;
        private String arguments;      // json string, e.g.: "{\"path\": \".\"}"
    }
}