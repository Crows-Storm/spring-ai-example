package com.crow.example.domain.chat.service;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DefaultToolService implements ToolService {

    // tool name -> callback
    private final Map<String, ToolCallback> byName = new ConcurrentHashMap<>();
    // class name -> tool name array
    private final Map<String, Set<String>> byCategory = new ConcurrentHashMap<>();

    public DefaultToolService(GitToolService gitTools, TreeForFileService treeTools) {
        this.register("git", gitTools); // register a git tool
        this.register("tree", treeTools);
//        toolService.register("npm", npmTools);
//        toolService.register("ssh", sshTools);
    }

    /**
     * register a tool bean to
     */
    public void register(String category, Object toolBean) {
        for (ToolCallback cb : ToolCallbacks.from(toolBean)) {
            byName.put(cb.getToolDefinition().name(), cb);
            byCategory.computeIfAbsent(category, k -> ConcurrentHashMap.newKeySet())
                    .add(cb.getToolDefinition().name());
        }
    }

    @Override
    public List<ToolCallback> resolve(Set<String> toolNames) {
        return toolNames.stream()
                .map(byName::get)
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public List<ToolCallback> byCategory(String category) {
        Set<String> names = byCategory.getOrDefault(category, Set.of());
        return resolve(names);
    }

    @Override
    public List<ToolCallback> all() {
        return new ArrayList<>(byName.values());
    }

    @Override
    public boolean exists(String toolName) {
        return byName.containsKey(toolName);
    }

    @Override
    public Set<String> availableToolNames(ToolContext context) {
        return byName.keySet();
    }
}
