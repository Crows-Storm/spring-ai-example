package com.crow.example.common.decorator;

import java.util.List;

public record ChatResult(
        String sessionID,

        String content,

        boolean awaitingDecision,

        List<String> awaitingOptions
) {
    public ChatResult(String conversationId, String content) {
        this(conversationId, content, false, List.of());
    }

    public ChatResult() {
        this(null, null, false, List.of());
    }

    public static ChatResult answer(String cid,
                             String content,
                             boolean awaitingDecision,
                             List<String> awaitingOptions) {
        return new ChatResult(cid, content, awaitingDecision, awaitingOptions);
    }

    public static ChatResult nothing() {
        return new ChatResult();
    }
}
