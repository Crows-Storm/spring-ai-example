package com.crow.example.common.decorator;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

//@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
//@JsonSubTypes({
//        @JsonSubTypes.Type(value = ChatResult.Answer.class, name = "answer"),
//        @JsonSubTypes.Type(value = ChatResult.PendingApproval.class, name = "pending"),
//        @JsonSubTypes.Type(value = ChatResult.Failed.class, name = "failed")
//})
@Schema(name = "ChatResult", description = "Answer | PendingApproval | Failed",
        oneOf = {ChatResult.Answer.class, ChatResult.PendingApproval.class, ChatResult.Failed.class})
public sealed interface ClientChatRequest permits ClientChatRequest.ApproveRequest, ClientChatRequest.ChatRequest {

    @Schema(name = "ApproveRequest", description = "Agent's approval request for the pending operation")
    record ApproveRequest(
            @Schema(description = "Session ID", example = "8b2f5b5e-9a71-4d5b-9c39-1a6f6f0f5f3b",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            String sessionID,

            @Schema(description = "Role ID", example = "123")
            Long roleId,

            @Schema(description = "model name", example = "gpt-4o-mini")
            String model,

            @Schema(description = "Pause point ID, from PendingApproval.pauseId",
                    example = "pause_01HZX...", requiredMode = Schema.RequiredMode.REQUIRED)
            String pauseId,

            @Schema(description = "User decision Map: key is PendingCall.key, value=true means agree, false means reject",
                    example = "{\"call_1\":true,\"call_2\":false}")
            @NotEmpty
            List<Decision> decisions
    ) implements ClientChatRequest {

        public record Decision(
                @NotBlank
                @Schema(description = "PendingCall the call id", example = "call_00_dw-efr-te2313-d2")
                String callId,

                @NotNull
                @Schema(description = "is allow", example = "true | false")
                Boolean allow,

                @Schema(description = "when allow=false, this reason response to model", example = "true | false")
                String reason
        ) {
        }
    }

    @Schema(name = "ChatRequest", description = "Chat request body")
    record ChatRequest(

            @Schema(description = "Model name; null = server default", example = "deepseek-flash")
            String model,

            @NotBlank
            @Schema(description = "User prompt", requiredMode = Schema.RequiredMode.REQUIRED)
            String userPrompt,

            @Schema(description = "Session id; empty = server creates one", nullable = true)
            String sessionId,

            @Schema(description = "role ID", nullable = true)
            long roleId,

            @Schema(description = "Workspace context reported by desktop client", nullable = true)
            Workspace workspace,

            @Schema(description = "Client capabilities for this turn", nullable = true)
            ClientCapabilities client
    ) implements ClientChatRequest {
    }

    @Schema(name = "ClientCapabilities", description = "Desktop client capability snapshot")
    record ClientCapabilities(
            @Schema(description = "Stable client id") String clientId,
            @Schema(description = "Virtual workspace root, e.g. '/'", example = "/") String virtualRoot,
            @Schema(description = "OS: windows|macos|linux") String os,
            @Schema(description = "Client-side tool names available now") List<String> tools,
            @Schema(description = "Client tool protocol version") Integer toolVersion
    ) {
    }
}