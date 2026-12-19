package com.crow.example.domain.chat.infrastructure.factory;

import com.crow.example.domain.chat.Role;
import com.crow.example.domain.chat.infrastructure.AgentRole;

public class EntityConversion {

    private EntityConversion() {}

    public static Role roleToObjectValue(AgentRole agentRole) {
        return new Role(
                agentRole.getId(),
                agentRole.getName(),
                agentRole.getDescription(),
                agentRole.getIdentity(),
                agentRole.getResponsibilities(),
                agentRole.getRules(),
                agentRole.getToolGuidance(),
                agentRole.getOutputStyle(),
                agentRole.getFallback()
        );
    }
}
