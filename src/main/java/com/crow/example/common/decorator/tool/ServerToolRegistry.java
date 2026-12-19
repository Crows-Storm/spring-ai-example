package com.crow.example.common.decorator.tool;

import com.crow.example.domain.chat.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
public class ServerToolRegistry {

    private final DefaultTool toolService;

    private final List<ToolCallback> globalToolCallbacks;

    public List<ToolCallback> global() {
        return globalToolCallbacks;
    }

    /**
     * 请求级工具集：服务端全局 + 角色工具 + 客户端代理工具，按名去重。
     * 不依赖 defaultTools 与 .tools() 的合并语义，全部在这里显式合成。
     */
    public List<ToolCallback> compose(List<ToolCallback> roleTools, List<ToolCallback> clientTools) {
        List<ToolCallback> all = new ArrayList<>(globalToolCallbacks);
        all.addAll(roleTools == null ? List.of() : roleTools);
        all.addAll(clientTools == null ? List.of() : clientTools);
        return dedupeByName(all);
    }

    public List<ToolCallback> resolve(Role role, List<ToolCallback> clientTools) {
        return compose(toolService.resolve(role.tools()), clientTools);
    }

    public List<ToolCallback> resolve(Set<String> toolNames, List<ToolCallback> clientTools) {
        return compose(toolService.resolve(toolNames), clientTools);
    }

    static List<ToolCallback> dedupeByName(List<ToolCallback> in) {
        Map<String, ToolCallback> map = new LinkedHashMap<>();
        for (ToolCallback t : in) {
            map.put(t.getToolDefinition().name(), t);
        }
        return new ArrayList<>(map.values());
    }
}