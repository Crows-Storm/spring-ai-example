package com.crow.example.common.decorator.micrometer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.deepseek.api.DeepSeekApi;

/**
 * 从 Spring AI 的 ChatResponse 中提取 token 用量。
 * 纯函数、无状态、不做累计、不上报——那些属于 TokenUsageRecorder。
 */
@Slf4j
public final class TokenUsageExtractor {

    private TokenUsageExtractor() {
    }

    public static TokenUsage of(ChatResponse reply) {
        if (reply == null) {
            return TokenUsage.unknown();
        }
        return of(reply.getMetadata().getUsage());
    }

    public static TokenUsage of(Usage usage) {
        if (usage == null) {
            return TokenUsage.unknown();
        }
        Integer prompt = usage.getPromptTokens();
        Integer completion = usage.getCompletionTokens();
        Integer total = usage.getTotalTokens();
        // 注意：getTotalTokens() 是 default 方法，null 会被算成 0，这里还原为 null
        if (prompt == null && completion == null && (total == null || total == 0)) {
            return TokenUsage.unknown();
        }

        // TODO: I want record cache hit token
        Object nativeUsage = usage.getNativeUsage();
        if (nativeUsage instanceof DeepSeekApi.Usage openAiUsage) {
            DeepSeekApi.Usage.PromptTokensDetails promptTokensDetails = openAiUsage.promptTokensDetails();

            assert promptTokensDetails != null;
            Integer hitTokens = promptTokensDetails.cachedTokens();
            Integer missToken = total - hitTokens;
            if (hitTokens != null && hitTokens > 0) {
                log.info("Cache hit token: {}", hitTokens);
            }
            if (missToken != null) {
                log.info("Cache miss tokens: {}", missToken);
            }
        }

        return new TokenUsage(
                prompt,
                completion,
                (total == null || total == 0) ? null : total,
                cacheRead(usage),
                cacheWrite(usage),
                reasoning(usage));
    }

    /**
     * 工具循环里一次业务轮次可能有多次模型调用，把多份用量合并。
     * 未知项被忽略，全未知返回 unknown。
     */
    public static TokenUsage merge(Iterable<ChatResponse> replies) {
        TokenUsage acc = TokenUsage.unknown();
        if (replies == null) {
            return acc;
        }
        for (ChatResponse r : replies) {
            acc = acc.plus(of(r));
        }
        return acc;
    }

    /**
     * 流式：usage 通常只在最后一个 chunk，且该 chunk 的 getResult() 可能为 null。
     * 这里只"取最后一次已知用量"，不做逐块相加（累计值相加会翻倍）。
     */
    public static TokenUsage lastKnown(Iterable<ChatResponse> chunks) {
        TokenUsage last = TokenUsage.unknown();
        if (chunks == null) {
            return last;
        }
        for (ChatResponse c : chunks) {
            TokenUsage u = of(c);
            if (u.isKnown()) {
                last = u;
            }
        }
        return last;
    }

    // ---- provider 差异隔离点：缓存/思考字段不是所有 Usage 实现都有 ----

    private static Long cacheRead(Usage usage) {
        try {
            return usage.getCacheReadInputTokens();
        } catch (Exception e) {
            return null;
        }
    }

    private static Long cacheWrite(Usage usage) {
        try {
            return usage.getCacheWriteInputTokens();
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer reasoning(Usage usage) {
        // 需要 provider 原生数据时走 getNativeUsage()，按具体类型取
        Object nativeUsage = usage.getNativeUsage();
        if (nativeUsage == null) {
            return null;
        }
        try {
            // 例：DeepSeek/OpenAI 兼容体的 completion_tokens_details.reasoning_tokens
            var m = nativeUsage.getClass().getMethod("completionTokenDetails");
            Object details = m.invoke(nativeUsage);
            if (details == null) {
                return null;
            }
            Object rt = details.getClass().getMethod("reasoningTokens").invoke(details);
            return (rt instanceof Integer i) ? i : null;
        } catch (Exception e) {
            return null;
        }
    }
}