package com.crow.example.common.decorator;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class MultiProviderModelRouter {

    private final Map<String, ChatClient> deepSeekModelProvider;

    public ChatClient getChatClient(String model) {
        return deepSeekModelProvider.get(model);
    }
}
