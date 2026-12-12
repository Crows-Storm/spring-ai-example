package com.crow.example.common.decorator;

import com.crow.example.common.domain.chat.WorkSpace;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "ChatRequest", description = "Chat request body")
public record ChatRequest(

        @Schema(description = "Name of the model to use", example = "gpt-4o-mini",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String model,

        @Schema(description = "User-provided prompt", example = "Help me implement a login feature using SMS verification codes",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String userPrompt,

        @Schema(description = "Session ID; if left empty, the server will automatically create one", example = "8b2f5b5e-9a71-4d5b-9c39-1a6f6f0f5f3b",
                nullable = true)
        String sessionID,

        @Schema(description = "Workspace context (optional)", nullable = true)
        WorkSpace workspace
) { }