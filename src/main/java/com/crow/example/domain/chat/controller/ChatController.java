package com.crow.example.domain.chat.controller;

import com.crow.example.common.decorator.ApproveRequest;
import com.crow.example.common.decorator.ChatRequest;
import com.crow.example.common.decorator.ChatResult;
import com.crow.example.domain.chat.service.AgentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
@Tag(name = "Chat", description = "Agent multi-turn chat and conversation workflow APIs")
public class ChatController {

    private final AgentService agentService;

    /**
     * Create a new chat session.
     * Before opening a chat, call this endpoint to obtain a sessionId (ConversationID)
     * which is used for subsequent multi-turn and continuous conversations.
     */
    @Operation(
            summary = "Create a new chat session",
            description = "Call this endpoint before opening a chat to obtain a sessionId "
                    + "(ConversationID), which is used for subsequent multi-turn and continuous conversations.",
            responses = @ApiResponse(
                    responseCode = "200",
                    description = "The newly created session ID",
                    content = @Content(
                            mediaType = MediaType.TEXT_PLAIN_VALUE,
                            schema = @Schema(type = "string",
                                    example = "8b2f5b5e-9a71-4d5b-9c39-1a6f6f0f5f3b")
                    )
            )
    )
    @GetMapping("/new")
    public String newChat() {
        String sessionId = openChat();
        log.debug("Created new chat session: {}", sessionId);
        return sessionId;
    }

    /**
     * Fast single-turn chat: no tool-call confirmation flow is involved.
     */
    @Operation(
            summary = "Fast chat",
            description = "Single-turn fast chat without tool-call confirmation. "
                    + "If sessionID is empty, a new session is created automatically."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Chat result",
                    content = @Content(schema = @Schema(implementation = ChatResult.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request parameters", content = @Content)
    })
    @PostMapping("/fast")
    public ChatResult fastChat(@RequestBody ChatRequest request) {
        String sessionId = resolveSessionId(request.sessionID());
        log.debug("fastChat sessionId={}, model={}", sessionId, request.model());
        return agentService.fastChat(sessionId, request.model(), request.userPrompt());
    }

    /**
     * Multi-turn chat: may return a final result or a PendingApproval awaiting user confirmation.
     *
     * <pre>
     * result example: {
     *   "status": "1",          // 0: done  1: Awaiting Confirm  2: fail
     *   "detail": "What was thought, what was done, how it was done, and what the outcome was",
     *   "spent": 134331211      // token usage
     * }
     * </pre>
     */
    @Operation(
            summary = "Send a message (multi-turn chat)",
            description = "Runs a multi-turn chat based on the given sessionID. The response is either "
                    + "a final Answer or a PendingApproval that requires user confirmation; "
                    + "the latter must be continued via /chat/approve."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Chat result (Answer or PendingApproval)",
                    content = @Content(schema = @Schema(implementation = ChatResult.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request parameters", content = @Content)
    })
    @PostMapping
    public ChatResult chat(@RequestBody ChatRequest request) {
        String sessionId = resolveSessionId(request.sessionID());
        log.debug("chat sessionId={}, model={}", sessionId, request.model());
        return agentService.handle(
                sessionId,
                request.model(),
                request.userPrompt(),
                request.workspace()
        );
    }

    /**
     * Approve or reject each tool call in a PendingApproval and resume execution.
     */
    @Operation(
            summary = "Approve / reject Agent's pending operations",
            description = "Decide on each call contained in a PendingApproval returned by /chat, "
                    + "then let the Agent continue execution or skip the calls."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Result after resuming execution",
                    content = @Content(schema = @Schema(implementation = ChatResult.class))),
            @ApiResponse(responseCode = "404", description = "pauseId does not exist or has expired",
                    content = @Content)
    })
    @PostMapping("/approve")
    public ChatResult approve(@RequestBody ApproveRequest request) {
        String sessionId = resolveSessionId(request.sessionID());
        log.debug("approve sessionId={}, pauseId={}, decisions={}",
                sessionId, request.pauseId(), request.decisions());
        return agentService.resume(
                sessionId,
                request.model(),
                request.pauseId(),
                request.decisions()
        );
    }

    /**
     * SSE streaming chat (TODO: not implemented yet).
     */
    @Operation(
            summary = "Streaming chat (Server-Sent Events)",
            description = "Pushes incremental Agent thoughts / answers via SSE. "
                    + "Clients can consume it with EventSource or fetch-stream.",
            responses = @ApiResponse(
                    responseCode = "200",
                    description = "SSE event stream",
                    content = @Content(mediaType = MediaType.TEXT_EVENT_STREAM_VALUE)
            )
    )
    @PostMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ChatResponse stream(@RequestBody ChatRequest request) {
        String sessionId = resolveSessionId(request.sessionID());
        log.info("stream chat requested, sessionId={}, model={}", sessionId, request.model());
        // TODO: push the token stream using SseEmitter / StreamingResponseBody
        return null;
    }

    /**
     * Register an Agent workflow definition.
     */
    @Operation(
            summary = "Create an Agent workflow",
            description = "Registers a workflow definition that the Agent can execute step by step.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = Object.class),
                            examples = @ExampleObject(
                                    name = "workflowSample",
                                    value = """
                                            {
                                              "name": "login-sms",
                                              "steps": [
                                                { "tool": "readFile", "args": { "path": "AuthConfig.java" } },
                                                { "tool": "applyPatch", "args": { "file": "AuthConfig.java" } }
                                              ]
                                            }
                                            """
                            )
                    )
            ),
            responses = @ApiResponse(responseCode = "200", description = "Whether the workflow was registered",
                    content = @Content(schema = @Schema(implementation = Boolean.class)))
    )
    @PostMapping("/new/work-flow")
    public boolean newWorkFlow(@RequestBody Object flow) {
        // TODO: persist / register the workflow
        log.info("newWorkFlow registered: {}", flow);
        return true;
    }

    // ------------------------------------------------------------------
    // Private helper methods
    // ------------------------------------------------------------------

    private String resolveSessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return openChat();
        }
        return sessionId;
    }

    private String openChat() {
        return UUID.randomUUID().toString();
    }
}
