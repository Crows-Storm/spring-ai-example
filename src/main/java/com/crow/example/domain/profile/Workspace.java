package com.crow.example.domain.profile;

import java.util.List;

public record Workspace(
        String name,
        String path,
        List<String> chats
) {
}
