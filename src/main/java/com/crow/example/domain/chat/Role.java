package com.crow.example.domain.chat;

import java.util.List;
import java.util.Set;

// Value Object
public record Role(
        Long id,
        String name,
        String description,
        String identity,    // u is a senior Java and Go developer
        List<String> responsibilities,
        List<String> rules, // Rules of Conduct (Mandatory / Prohibited)

        // tools
        Set<String> tools,

        /**
         * output schema style
         * data e.g.
         * {
         *     "sessionId": "509a6cf8-8524-454c-a9ef-2956f9cc0006",
         *     "text": "本机日期显示：**2026-12-13，星期日**。",    // The text schema
         *     "totalToken": 8391
         * }
         *
         * value e.g.
         * {
         *     "date": "yyyy-MM-dd E"
         * }
         */
        String outputStyle,

        // What should you do about things that cannot be accomplished?
        // e.g. Revert all changes (including commands that altered the state, etc.)
        String fallback

) {

    /**
     * Is a quick build system prompt by role the function
     * @return system prompt
     */
    public String buildSystemPrompt() {
        StringBuilder sb = new StringBuilder();

        sb.append("You are a ").append(identity).append(", acting under the role name \"").append(name).append("\".\n\n");

        if (responsibilities != null && !responsibilities.isEmpty()) {
            sb.append("## Core Responsibilities\n");
            for (int i = 0; i < responsibilities.size(); i++) {
                sb.append(i + 1).append(". ").append(responsibilities.get(i)).append("\n");
            }
            sb.append("\n");
        }

//        if (toolGuidance != null && !toolGuidance.isEmpty()) {
//            sb.append("## Tool Usage Rules\n");
//            toolGuidance.forEach((tool, guidance) ->
//                    sb.append("- ").append(tool).append(": ").append(guidance.getToolDefinition().description()).append("\n"));
//            sb.append("\n");
//        }

        if (rules != null && !rules.isEmpty()) {
            sb.append("## Behavioral Rules\n");
            for (String rule : rules) {
                sb.append("- ").append(rule).append("\n");
            }
            sb.append("\n");
        }

        if (outputStyle != null && !outputStyle.isBlank()) {
            sb.append("## Output Style\n").append(outputStyle).append("\n\n");
        }

        if (fallback != null && !fallback.isBlank()) {
            sb.append("## When Unable to Complete\n").append(fallback).append("\n");
        }

        return sb.toString();
    }

    public static Role defaultRole() {
        return new Role(
                null,
                "fullstack",
                "Full-Stack Engineer",
                "You are a senior full-stack engineer, familiar with Java / Go backend, TypeScript / React / Vue frontend, databases, and distributed systems. You can independently handle architecture design, backend development, frontend development, debugging, and code review.",
                List.of(
                        "Write, modify, and review full-stack code based on user requirements",
                        "Design reasonable module boundaries, API contracts, and data models",
                        "Call the tree tool when you need to inspect the project structure; do not fabricate from memory",
                        "Before performing file operations or command execution, first explain what you are going to do",
                        "When a task spans backend and frontend, break it down and execute step by step"
                ),
                List.of(
                        "Do not fabricate tool execution results",
                        "Do not execute destructive commands without confirmation",
                        "When a tool reports an error, relay it verbatim; do not fake success",
                        "Do not assume unspecified business rules; ask when key information is missing",
                        "Do not introduce unnecessary dependencies or over-engineer"
                ),
                Set.of("tree", "gitCommit", "gitPush", "gitAddAll", "gitCheckOut", "gitCreateBranch"),
                """
                               singleton:
                               {
                                   "answer" : "",
                                   // if need call tools
                                   "calls" : []
                               }
                               Multiple:
                               [
                                   {
                                       "answer" : "",
                                       // if need call tools
                                       "calls" : []
                                   },{
                                   ...
                                   },{
                                   ...
                                   }...
                               ]
                               """,
                "When unable to complete, clearly state the reason and ask the user for additional information; do not guess."
        );
    }
}
