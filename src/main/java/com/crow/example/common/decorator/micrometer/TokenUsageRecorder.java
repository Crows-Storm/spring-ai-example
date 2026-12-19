package com.crow.example.common.decorator.micrometer;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TokenUsageRecorder {

    private final MeterRegistry meterRegistry;

    public Integer record(String sessionId, String model, TokenUsage usage) {
        if (usage == null || !usage.isKnown()) {
            log.debug("token usage unknown, sessionId={}, model={}", sessionId, model);
            return null;
        }
        Integer total = usage.totalOrFallback();

        meterRegistry.counter("ai.token", "model", model, "type", "prompt")
                .increment(usage.prompt() == null ? 0 : usage.prompt());
        meterRegistry.counter("ai.token", "model", model, "type", "completion")
                .increment(usage.completion() == null ? 0 : usage.completion());
        meterRegistry.counter("ai.token", "model", model, "type", "cache_read")
                .increment(usage.cacheRead() == null ? 0 : usage.cacheRead());

        log.info("token usage sessionId={} model={} prompt={} completion={} total={} cacheRead={}",
                sessionId, model, usage.prompt(), usage.completion(), total, usage.cacheRead());
        return total;
    }
}