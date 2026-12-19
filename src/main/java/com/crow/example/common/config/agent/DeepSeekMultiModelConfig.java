package com.crow.example.common.config.agent;

import com.crow.example.common.decorator.ModelName;
import com.crow.example.common.decorator.tool.DefaultTool;
import org.springaicommunity.agent.tools.FileSystemTools;
import org.springaicommunity.agent.tools.ShellTools;
import org.springaicommunity.agent.tools.SmartWebFetchTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.ai.deepseek.api.DeepSeekApi;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.*;

@Configuration
public class DeepSeekMultiModelConfig {

    @Bean("deepSeekModelProvider")
    public Map<String, ChatClient> deepSeekChatClient(
            @Value("${spring.ai.deepseek.api-key}") String apiKey,
            List<Advisor> defaultSessionAdvisors,
            DefaultTool toolService) {
//        List<ToolCallback> toolCallbackList = toolService.all();

        Map<String, ChatClient> result = new HashMap<>();

        DeepSeekApi api = DeepSeekApi.builder().apiKey(apiKey).build();

        ChatClient toolChatClient = ChatClient.builder(
                        DeepSeekChatModel.builder()
                                .deepSeekApi(api)
                                .options(DeepSeekChatOptions.builder()
                                        .model(ModelName.DEEP_SEEK_FLASH.getName())
//                                        .temperature(0.7)
                                        .build())
                                .build())
//                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();

        ChatClient.Builder deepSeekFlashBuilder = ChatClient.builder(
                        DeepSeekChatModel.builder()
                                .deepSeekApi(api)
                                .options(DeepSeekChatOptions.builder()
                                        .model(ModelName.DEEP_SEEK_FLASH.getName())
//                                        .temperature(0.7)
                                        .build())
                                .build())
                .defaultAdvisors(defaultSessionAdvisors);

        List<Object> tools = new ArrayList<>();
        tools.add(SmartWebFetchTool.builder(toolChatClient).build());
        tools.add(FileSystemTools.builder().build());
        tools.add(ShellTools.builder().build());
//        tools.addAll(toolCallbackList);

        deepSeekFlashBuilder.defaultTools(
                tools
        );
        result.put(ModelName.DEEP_SEEK_FLASH.getName(), deepSeekFlashBuilder.build());

        ChatClient.Builder deepSeekProBuilder = ChatClient.builder(
                        DeepSeekChatModel.builder()
                                .deepSeekApi(api)
                                .options(DeepSeekChatOptions.builder()
//                                        .thinking(Thinking.ENABLED)
//                                        .reasoningEffort(DeepSeekApi.ChatCompletionRequest.ReasoningEffort.HIGH)
                                        .model(ModelName.DEEP_SEEK_PRO.getName())
//                                        .temperature(0.7)
                                        .build())
                                .build())
                .defaultAdvisors(defaultSessionAdvisors);

        deepSeekProBuilder.defaultTools(
                tools
        );
        result.put(ModelName.DEEP_SEEK_PRO.getName(), deepSeekProBuilder.build());

        return result;
    }
}
