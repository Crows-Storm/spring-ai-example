//package com.crow.example.common.config.agent;
//
//import com.crow.example.common.decorator.ModelName;
//import com.crow.example.common.decorator.ModelRegistry;
//import com.crow.example.common.decorator.tool.ServerToolRegistry;
//import org.springframework.ai.chat.client.ChatClient;
//import org.springframework.ai.deepseek.DeepSeekChatModel;
//import org.springframework.ai.deepseek.DeepSeekChatOptions;
//import org.springframework.ai.deepseek.api.DeepSeekApi;
//import org.springframework.aop.Advisor;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.util.HashMap;
//import java.util.List;
//import java.util.Map;
//
//@Configuration(proxyBeanMethods = false)
//public class ModelRegistryConfig {
//
//    @Bean
//    ModelRegistry modelRegistry(
//            @Value("${spring.ai.deepseek.api-key}") String apiKey,
//            List<Advisor> defaultSessionAdvisors,
//            ServerToolRegistry serverTools) {
//
//        DeepSeekApi api = DeepSeekApi.builder().apiKey(apiKey).build();
//        Map<String, ChatClient> clients = new HashMap<>();
//
//        for (ModelName m : ModelName.values()) {
//            ChatClient client = ChatClient.builder(
//                            DeepSeekChatModel.builder()
//                                    .deepSeekApi(api)
//                                    .options(DeepSeekChatOptions.builder()
//                                            .model(m.getName())
//                                            .temperature(0.3)
//                                            .build())
//                                    .build())
//                    .defaultAdvisors(defaultSessionAdvisors)
//                    .defaultTools(serverTools.global())
//                    .build();
//            clients.put(m.getName(), client);
//        }
//        return new ModelRegistry(clients);
//    }
//}
