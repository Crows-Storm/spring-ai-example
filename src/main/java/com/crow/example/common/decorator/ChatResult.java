package com.crow.example.common.decorator;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ChatResult.Answer.class, name = "answer"),
        @JsonSubTypes.Type(value = ChatResult.PendingApproval.class, name = "pending"),
        @JsonSubTypes.Type(value = ChatResult.Failed.class, name = "failed")
})
@Schema(name = "ChatResult", description = "Answer | PendingApproval | Failed",
        oneOf = {ChatResult.Answer.class, ChatResult.PendingApproval.class, ChatResult.Failed.class})
public sealed interface ChatResult permits ChatResult.Answer, ChatResult.PendingApproval, ChatResult.Failed {

    String sessionId();
    Integer totalToken();

    @Schema(name = "Answer")
    record Answer(String sessionId, String text, Integer totalToken,
                  List<ToolCallView> executedTools) implements ChatResult {}

    @Schema(name = "PendingApproval")
    record PendingApproval(String sessionId, String pauseId, List<PendingCall> calls,
                           Integer totalToken, String expiresAt) implements ChatResult {}

    @Schema(name = "Failed")
    record Failed(String sessionId, String code, String message, Integer totalToken) implements ChatResult {}

    record PendingCall(String key, String toolName, String arguments,
                       boolean needsConfirmation, String riskHint) {}

    record ToolCallView(String toolName, String status, Long durationMs) {}
}