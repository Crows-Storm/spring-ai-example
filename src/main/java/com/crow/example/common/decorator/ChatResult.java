package com.crow.example.common.decorator;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(
        name = "ChatResult",
        description = "Conversation results: Answer=final answer, PendingApproval=operation requiring manual confirmation",
        oneOf = {ChatResult.Answer.class, ChatResult.PendingApproval.class}
)
public sealed interface ChatResult permits ChatResult.Answer, ChatResult.PendingApproval {

//    @Schema(description = "Token usage of this turn")
//    Usage usage();

    @Schema(name = "Answer", description = "Agent's final answer")
    record Answer(
            @Schema(description = "Session ID") String sessionId,
            @Schema(description = "Answer text") String text
    ) implements ChatResult { }

    @Schema(name = "PendingApproval", description = "Agent is paused, waiting for user confirmation of the operation")
    record PendingApproval(
            @Schema(description = "Session ID") String sessionId,
            @Schema(description = "Pause point ID, used to call /chat/approve") String pauseId,
            @Schema(description = "List of tool calls to be confirmed") List<PendingCall> calls
    ) implements ChatResult { }

    @Schema(name = "PendingCall", description = "Single pending tool call")
    record PendingCall(
            @Schema(description = "Decision key, corresponding to the key of ApproveRequest.decisions") String key,
            @Schema(description = "Tool Name") String toolName,
            @Schema(description = "Tool parameters (JSON string)") String arguments,
            @Schema(description = "Whether manual confirmation is required") boolean needsConfirmation
    ) { }
}