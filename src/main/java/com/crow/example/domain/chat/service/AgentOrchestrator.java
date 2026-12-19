package com.crow.example.domain.chat.service;

import com.crow.example.common.decorator.*;
import com.crow.example.common.decorator.micrometer.TokenUsageExtractor;
import com.crow.example.common.decorator.micrometer.TokenUsageRecorder;
import com.crow.example.common.decorator.tool.ServerToolRegistry;
import com.crow.example.common.decorator.tool.ToolService;
import com.crow.example.domain.chat.PendingTurn;
import com.crow.example.domain.chat.Role;
import com.crow.example.domain.chat.infrastructure.AgentRole;
import com.crow.example.domain.chat.infrastructure.factory.EntityConversion;
import com.crow.example.domain.chat.infrastructure.repository.PauseStore;
import com.crow.example.domain.chat.infrastructure.repository.SessionContextStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.*;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.SessionEvent;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentOrchestrator {

    private final ToolCallingManager toolCallingManager;
    private final ServerToolRegistry serverTools;

    private final MultiProviderModelRouter modelRouter;

    private final SessionContextStore sessionStore;
    private final SessionService sessionService;
    private final PauseStore pauseStore;

    private final TokenUsageRecorder tokenUsageRecorder;
    private final AgentRoleService agentRoleService;
    private final ToolService toolService;

    public ChatResult handle(String sessionId, ClientChatRequest.ChatRequest req) {
        SessionContext ctx = sessionStore.upsert(sessionId, req);
        ChatClient client = modelRouter.getChatClient(ctx.model());

        // load tools by role
        Role role = loadRole(req.roleId());
        List<ToolCallback> tools = serverTools.resolve(
                role,
                serverTools.resolve(role.tools(), serverTools.global())
        );

        Map<String, Object> toolContext = Map.of(
                "virtualRoot", ctx.workspace().getRoot(),
                "sessionId", sessionId,
                "clientId", ctx.clientId()
        );

        try {
            ChatResponse reply = client.prompt()
                    .system(role.buildSystemPrompt())
                    .user(req.userPrompt())
                    .advisors(SessionAdvisors.session(sessionId))
                    .tools(tools)
                    .toolContext(toolContext)
                    .call()
                    .chatResponse();
            Integer turnToken = tokenUsageRecorder.record(sessionId, ctx.model(), TokenUsageExtractor.of(reply));

            // Notice: When paused, `content()` is often empty; you must use `chatResponse()` to check.
            List<String> awaiting = ToolCallDecisions.awaitingDecision(reply);

            SessionContext oldCtx = sessionStore.require(sessionId);
            List<Integer> tokens = oldCtx.tokens();
            tokens.add(turnToken);
            // update session context
            sessionStore.updateCtx(new SessionContext(
                    sessionId,
                    oldCtx.clientId(),
                    oldCtx.roleId(),
                    oldCtx.workspace(),
                    oldCtx.clientTools(),
                    oldCtx.model(),
                    tokens,
                    System.currentTimeMillis()
            ));
            if (!awaiting.isEmpty()) {
                return pause(sessionId, reply, tools, ctx);
            }

            List<ChatResult.ToolCallView> callViews = new ArrayList<>();
            for (AssistantMessage.ToolCall toolCall : reply.getResult().getOutput().getToolCalls()) {
                callViews.add(
                        new ChatResult.ToolCallView(
                                toolCall.name(),
                                "READY",
                                30000L  // 30s
                        )
                );
            }

            return new ChatResult.Answer(
                    sessionId,
                    reply.getResult().getOutput().getText(),
                    turnToken,
                    callViews
            );
        } catch (Exception e) {
            log.error("chat failed sessionId={}", sessionId, e);
            return new ChatResult.Failed(sessionId, "INTERNAL_ERROR", e.getMessage(), null);
        }
    }

    private Role loadRole(Long roleId) {
        // load role
        Optional<AgentRole> agentRoleOptional = agentRoleService.findById(roleId);
        return agentRoleOptional.map(EntityConversion::roleToObjectValue).orElseGet(Role::defaultRole);
    }

    private ChatResult pause(String sessionId, ChatResponse reply, List<ToolCallback> tools, SessionContext ctx) {

        String pauseId = UUID.randomUUID().toString();

        List<AssistantMessage.ToolCall> toolCalls = Optional.ofNullable(reply)
                .map(ChatResponse::getResult)
                .map(Generation::getOutput)
                .map(AssistantMessage::getToolCalls)
                .orElse(List.of());

        if (toolCalls.isEmpty()) {
            return new ChatResult.Failed(sessionId, "NO_TOOLS", pauseId, null);
        }

        Integer turnToken = tokenUsageRecorder.record(sessionId, ctx.model(), TokenUsageExtractor.of(reply));

        SessionContext oldCtx = sessionStore.require(sessionId);
        List<Integer> tokens = oldCtx.tokens();
        // update session context
        sessionStore.updateCtx(new SessionContext(
                sessionId,
                oldCtx.clientId(),
                oldCtx.roleId(),
                oldCtx.workspace(),
                oldCtx.clientTools(),
                oldCtx.model(),
                tokens,
                System.currentTimeMillis()
        ));

        List<ChatResult.ToolCallView> callViews = new ArrayList<>();
        for (AssistantMessage.ToolCall toolCall : reply.getResult().getOutput().getToolCalls()) {
            callViews.add(
                    new ChatResult.ToolCallView(
                            toolCall.name(),
                            "READY",
                            30000L  // 30s
                    )
            );
        }

        if (toolCalls.isEmpty()) {
            log.warn("pause() called without toolCalls, sessionId={}", sessionId);

            return new ChatResult.Answer(
                    sessionId,
                    reply.getResult().getOutput().getText(),
                    turnToken,
                    callViews
            );
        }

        List<ChatResult.PendingCall> calls = toolCalls.stream()
                .map(tc -> new ChatResult.PendingCall(
                        tc.id(),    // e.g.: call_00_ET_HjcpkFGy2oDfrnNYE0FQ3786
                        tc.name(),
                        tc.arguments(),
                        needsConfirmation(tc, tools),
                        "Follow the tool instructions to avoid risks.")).toList();

        // sessionService.getMessages(...) the full history
//        List<Message> conversation = sessionService.getMessages(sessionId);

        pauseStore.save(PendingTurn.builder()
                .pauseId(pauseId)
                .sessionId(sessionId)
                .model(ctx.model())
                .clientId(ctx.clientId())
                .virtualRoot(ctx.workspace().getRoot())
                .calls(calls.stream()
                        .map(c -> new PendingTurn.PendingCallView(
                                c.key(),
                                c.toolName(),
                                c.arguments(),
                                c.riskHint()
                        ))
                        .toList())
                .toolNames(tools.stream()
                        .map(t -> t.getToolDefinition().name())
                        .toList())
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plus(Duration.ofMinutes(30)))
                .build());

//        Integer turnToken = tokenUsageRecorder.record(sessionId, ctx.model(), TokenUsageExtractor.of(reply));
//        ctx.tokens().add(turnToken);

        return new ChatResult.PendingApproval(
                sessionId,
                pauseId,
                calls,
                turnToken,
                Instant.now().plus(Duration.ofMinutes(30)).toString()
        );
    }

    private boolean needsConfirmation(AssistantMessage.ToolCall tc, List<ToolCallback> tools) {
        // filter by tc name
        List<ToolCallback> toolCallbacks = tools.stream().filter(t -> t.getToolDefinition().name().equals(tc.name())).toList();
        if (toolCallbacks.isEmpty()) {
            return false;
        }
        // tc in tools is requires confirm?
        return toolCallbacks.getFirst().getToolMetadata().requiresConfirmation();
    }

    public ChatResult resume(ClientChatRequest.ApproveRequest req) {
        PendingTurn turn = pauseStore.load(req.pauseId())
                .orElseThrow(() -> new BizException("PAUSE_NOT_FOUND", req.pauseId()));

        if (turn.isExpired()) throw new BizException("PAUSE_EXPIRED", req.pauseId());

        List<ToolCallDecision> decisions = req.decisions().stream()
                .map(d -> d.allow()
                        ? ToolCallDecision.allow(d.callId())
                        : ToolCallDecision.deny(d.callId(),
                        d.reason() == null ? "The user declined the operation." : d.reason()))
                .toList();

        ChatClient client = modelRouter.getChatClient(req.model());

        // load tools by role
        List<ToolCallback> tools = toolService.resolve(new HashSet<>(turn.getToolNames()));

        List<Message> history = sessionService.getEvents(turn.getSessionId(), EventFilter.all())
                .stream()
                .map(SessionEvent::getMessage)
                .toList();

        Prompt prompt = new Prompt(
                history,
                ToolCallingChatOptions.builder().toolCallbacks(tools).build()
        );

//        Prompt prompt = new Prompt(turn.getConversation(), ToolCallingChatOptions.builder().toolCallbacks(tools).build());

        // how to call execute tool calls
        ToolExecutionResult result = toolCallingManager.executeToolCalls(
                prompt,
                rebuildChatResponse(turn),
                ToolCallDecisions.of(decisions.toArray(new ToolCallDecision[0]))
        );
        pauseStore.remove(turn.getPauseId());

        ChatResponse reply = client.prompt()
                .messages(result.conversationHistory())
                .advisors(SessionAdvisors.session(req.sessionID()))
                .tools(tools)
                .toolContext(Map.of("virtualRoot", turn.getVirtualRoot(), "sessionId", req.sessionID()))
                .call()
                .chatResponse();

        List<String> awaiting = ToolCallDecisions.awaitingDecision(reply);

        // update token to session context
        SessionContext ctx = sessionStore.require(req.sessionID());
        Integer turnToken = tokenUsageRecorder.record(req.sessionID(), req.model(), TokenUsageExtractor.of(reply));

        SessionContext oldCtx = sessionStore.require(req.sessionID());
        List<Integer> tokens = oldCtx.tokens();
        // update session context
        sessionStore.updateCtx(new SessionContext(
                req.sessionID(),
                oldCtx.clientId(),
                oldCtx.roleId(),
                oldCtx.workspace(),
                oldCtx.clientTools(),
                oldCtx.model(),
                tokens,
                System.currentTimeMillis()
        ));
        sessionStore.updateCtx(ctx);

        List<ChatResult.ToolCallView> callViews = new ArrayList<>();
        for (AssistantMessage.ToolCall toolCall : reply.getResult().getOutput().getToolCalls()) {
            callViews.add(
                    new ChatResult.ToolCallView(
                            toolCall.name(),
                            "READY",
                            30000L  // 30s
                    )
            );
        }
        if (awaiting.isEmpty()) {
            return new ChatResult.Answer(
                    req.sessionID(),
                    reply.getResult().getOutput().getText(),
                    turnToken,
                    callViews
            );
        }
        return pause(req.sessionID(), reply, tools, sessionStore.require(req.sessionID()));
    }

    private ChatResponse rebuildChatResponse(PendingTurn turn) {
        List<SessionEvent> events = sessionService.getEvents(turn.getSessionId(), EventFilter.all());

        Set<String> targetCallIds = turn.getCalls().stream()
                .map(PendingTurn.PendingCallView::getId)
                .collect(Collectors.toSet());

        AssistantMessage assistantMessage = events.stream()
                .map(SessionEvent::getMessage)
                .filter(m -> m instanceof AssistantMessage am && !am.getToolCalls().isEmpty())
                .map(m -> (AssistantMessage) m)
                .filter(am -> am.getToolCalls().stream()
                        .anyMatch(tc -> targetCallIds.contains(tc.id())))
                .findFirst()
                .orElseThrow(() -> new BizException("TOOL_CALL_NOT_FOUND", "In Session not find call id: " + targetCallIds));

        return new ChatResponse(
                List.of(new Generation(assistantMessage)),
                ChatResponseMetadata.builder().model(turn.getModel()).build());
    }

//    private void updateSessionContext(String sessionId) {
//        sessionStore.updateCtx(sessionContext);
//    }
}