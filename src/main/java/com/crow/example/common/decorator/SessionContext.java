package com.crow.example.common.decorator;

import java.util.List;

public record SessionContext(
        String sessionId,
        String clientId,
        Long roleId,
        Workspace workspace,
        List<String> clientTools,
        String model,
        List<Integer> tokens,
        long updatedAt
) {
}