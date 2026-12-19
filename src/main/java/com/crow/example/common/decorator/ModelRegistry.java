package com.crow.example.common.decorator;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.ai.chat.client.ChatClient;

import java.util.Map;

@Getter
@AllArgsConstructor
public class ModelRegistry {

    private final Map<String, ChatClient> clients;

    public ChatClient get(String model) {
        ChatClient c = clients.get(model);
        if (c == null) throw new BizException("MODEL_NOT_SUPPORTED", model);
        return c;
    }
}