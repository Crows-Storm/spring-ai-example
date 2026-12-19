package com.crow.example.common.decorator.micrometer;


import java.util.function.BinaryOperator;

/**
 * 一次模型调用的 token 用量。不可变值对象。
 * total 语义：prompt + completion（与 provider 返回值一致，不额外推导）。
 */
public record TokenUsage(
        Integer prompt,
        Integer completion,
        Integer total,
        Long cacheRead,        // 命中缓存的输入 token（provider 支持时才有）
        Long cacheWrite,       // 写入缓存的输入 token
        Integer reasoning      // 思考链 token（thinking 模型）
) {

    private static final TokenUsage UNKNOWN =
            new TokenUsage(null, null, null, null, null, null);

    public static TokenUsage unknown() {
        return UNKNOWN;
    }

    public boolean isKnown() {
        return prompt != null || completion != null || total != null;
    }

    public Integer totalOrFallback() {
        if (total != null && total > 0) {
            return total;
        }
        if (prompt == null && completion == null) {
            return null;
        }
        return (prompt == null ? 0 : prompt) + (completion == null ? 0 : completion);
    }

    public long uncachedPrompt() {
        long p = (prompt == null) ? 0 : prompt;
        long r = (cacheRead == null) ? 0 : cacheRead;
        long w = (cacheWrite == null) ? 0 : cacheWrite;
        return Math.max(0, p - r - w);
    }

    public TokenUsage plus(TokenUsage other) {
        if (other == null || !other.isKnown()) {
            return this;
        }
        if (!this.isKnown()) {
            return other;
        }
        return new TokenUsage(
                add(this.prompt, other.prompt),
                add(this.completion, other.completion),
                add(this.total, other.total),
                addL(this.cacheRead, other.cacheRead),
                addL(this.cacheWrite, other.cacheWrite),
                add(this.reasoning, other.reasoning));
    }

    private static Integer add(Integer a, Integer b) {
        return (a == null && b == null) ? null : (a == null ? b : (b == null ? a : a + b));
    }

    private static Long addL(Long a, Long b) {
        return (a == null && b == null) ? null : (a == null ? b : (b == null ? a : a + b));
    }
}