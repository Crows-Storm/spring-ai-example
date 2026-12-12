package com.crow.example.common.decorator;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@Schema(name = "ApproveRequest", description = "Agent's approval request for the pending operation")
public record ApproveRequest(

        @Schema(description = "Session ID", example = "8b2f5b5e-9a71-4d5b-9c39-1a6f6f0f5f3b",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String sessionID,

        @Schema(description = "model name", example = "gpt-4o-mini")
        String model,

        @Schema(description = "Pause point ID, from PendingApproval.pauseId",
                example = "pause_01HZX...", requiredMode = Schema.RequiredMode.REQUIRED)
        String pauseId,

        @Schema(description = "User decision Map: key is PendingCall.key, value=true means agree, false means reject",
                example = "{\"call_1\":true,\"call_2\":false}")
        Map<String, Boolean> decisions
) { }