package com.crow.example.common.decorator.tool;

import org.springframework.ai.tool.ToolCallback;

import java.util.List;
import java.util.Set;

/**
 * Responsible for the registration, parsing, and on-demand assembly of tools
 */
public interface ToolService {

    /**
     * Resolves the corresponding ToolCallback based on the tool names requested by the model.
     * When resuming execution, this ensures that only the tools involved in the current request are passed to the ToolCallingManager.
     *
     * @param toolNames A collection of tool names requested by the model in the current call.
     * @return The matched callback(s); unregistered tools are ignored (or, depending on the implementation, may trigger an exception).
     */
    List<ToolCallback> resolve(Set<String> toolNames);

    /**
     * Retrieves all tool callbacks associated with a given tool category.
     * For example, if category = "git", it returns all methods annotated with @Tool under "gitTools".
     *
     * @param category The identifier for the tool category.
     * @return A list of tool callbacks belonging to that category.
     */
    List<ToolCallback> byCategory(String category);

    List<ToolCallback> all();

    boolean exists(String toolName);

    Set<String> availableToolNames(ToolContext context);
}