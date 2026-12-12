package com.crow.example.common.config.agent;

import com.crow.example.common.decorator.ModelName;
import org.springaicommunity.agent.tools.BraveWebSearchTool;
import org.springaicommunity.agent.tools.FileSystemTools;
import org.springaicommunity.agent.tools.ShellTools;
import org.springaicommunity.agent.tools.SmartWebFetchTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.ai.deepseek.api.DeepSeekApi;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Configuration
public class DeepSeekMultiModelConfig {

    @Bean("deepSeekModelProvider")
    public Map<String, ChatClient> deepSeekChatClient(
            @Value("${spring.ai.deepseek.api-key}") String apiKey,
            List<Advisor> defaultSessionAdvisors) {
        Map<String, ChatClient> result = new HashMap<>();

        DeepSeekApi api = DeepSeekApi.builder().apiKey(apiKey).build();

        ChatClient toolChatClient = ChatClient.builder(
                        DeepSeekChatModel.builder()
                                .deepSeekApi(api)
                                .options(DeepSeekChatOptions.builder()
                                        .model(ModelName.DEEP_SEEK_FLASH.getName())
                                        .temperature(0.7)
                                        .build())
                                .build())
                .build();

        ChatClient.Builder deepSeekFlashBuilder = ChatClient.builder(
                        DeepSeekChatModel.builder()
                                .deepSeekApi(api)
                                .options(DeepSeekChatOptions.builder()
                                        .model(ModelName.DEEP_SEEK_FLASH.getName())
                                        .temperature(0.7)
                                        .build())
                                .build())
                .defaultAdvisors(defaultSessionAdvisors);

        deepSeekFlashBuilder.defaultTools(
                SmartWebFetchTool.builder(toolChatClient).build(),
                FileSystemTools.builder().build(),
                ShellTools.builder().build()
        );
        result.put(ModelName.DEEP_SEEK_FLASH.getName(), deepSeekFlashBuilder.build());

        ChatClient.Builder deepSeekProBuilder = ChatClient.builder(
                        DeepSeekChatModel.builder()
                                .deepSeekApi(api)
                                .options(DeepSeekChatOptions.builder()
                                        .model(ModelName.DEEP_SEEK_PRO.getName())
                                        .temperature(0.7)
                                        .build())
                                .build())
                .defaultAdvisors(defaultSessionAdvisors);

        deepSeekProBuilder.defaultTools(
                SmartWebFetchTool.builder(toolChatClient).build(),
                FileSystemTools.builder().build(),
                ShellTools.builder().build()
        );
        result.put(ModelName.DEEP_SEEK_PRO.getName(), deepSeekProBuilder.build());

        return result;
    }
}
