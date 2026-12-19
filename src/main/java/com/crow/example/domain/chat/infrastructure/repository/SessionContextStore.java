package com.crow.example.domain.chat.infrastructure.repository;

import com.crow.example.common.decorator.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class SessionContextStore {

    private final Map<String, SessionContext> cache = new ConcurrentHashMap<>();

    public SessionContext upsert(String sessionId, ClientChatRequest.ChatRequest req) {
        Workspace ws = req.workspace();
        ClientChatRequest.ChatRequest.ClientCapabilities c = req.client();
        SessionContext ctx = new SessionContext(
                sessionId,
                c == null ? "unknown" : c.clientId(),
                req.roleId(),
                ws == null || ws.getRoot() == null ? new Workspace("def workspace", "./") : ws,
                c == null ? List.of() : c.tools(),
                req.model(),
                List.of(),
                System.currentTimeMillis()
        );
        cache.put(sessionId, ctx);
        return ctx;
    }

    public void updateCtx(SessionContext ctx) {
        cache.put(ctx.sessionId(), ctx);
    }

    public SessionContext require(String sessionId) {
        SessionContext ctx = cache.get(sessionId);
        if (ctx == null) throw new BizException("SESSION_NOT_FOUND", sessionId);
        return ctx;
    }
}