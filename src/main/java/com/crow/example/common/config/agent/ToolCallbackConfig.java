//package com.crow.example.common.config.agent;
//
//import org.springframework.ai.support.ToolCallbacks;
//import org.springframework.ai.tool.ToolCallback;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.util.ArrayList;
//import java.util.List;
//
//@Configuration(proxyBeanMethods = false)
//public class ToolCallbackConfig {
//
//    @Bean
//    SystemTimeTool systemTimeTool() {
//        return new SystemTimeTool();
//    }
//
//    @Bean
//    List<ToolCallback> globalToolCallbacks(SystemTimeTool timeTool) {
//        return new ArrayList<>(ToolCallbacks.from(timeTool));
//    }
//}
