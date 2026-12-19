//package com.crow.example.domain.chat.factory;
//
//import com.crow.example.common.decorator.SessionContext;
//import lombok.RequiredArgsConstructor;
//import org.springframework.ai.tool.ToolCallback;
//import org.springframework.ai.tool.function.FunctionToolCallback;
//import org.springframework.stereotype.Component;
//
//import java.time.Duration;
//import java.util.ArrayList;
//import java.util.List;
//import java.util.Map;
//import java.util.Objects;
//
//@Component
//@RequiredArgsConstructor
//public class ClientToolFactory {
//
//    private final DesktopGateway gateway;
//
//    public List<ToolCallback> create(SessionContext ctx) {
//        List<ToolCallback> list = new ArrayList<>();
//        for (String name : ctx.clientTools()) {
//            list.add(switch (name) {
//                case "list_dir"   -> readOnly("list_dir", "列出工作区目录结构（只读）", ctx);
//                case "read_file"  -> readOnly("read_file", "读取工作区文件", ctx);
//                case "write_files"-> risky("write_files", "批量写入工作区文件（会落盘）", ctx);
//                case "shell"      -> risky("shell", "在用户本机执行命令", ctx);
//                default -> null;
//            });
//        }
//        return list.stream().filter(Objects::nonNull).toList();
//    }
//
//    private ToolCallback readOnly(String name, String desc, SessionContext ctx) {
//        return FunctionToolCallback.builder(name, (Map<String, Object> args) -> forward(name, args, ctx))
//                .description(desc)
//                .inputType(Map.class)
//                .build();
//    }
//
//    private ToolCallback risky(String name, String desc, SessionContext ctx) {
//        return FunctionToolCallback.builder(name, (Map<String, Object> args) -> forward(name, args, ctx))
//                .description(desc)
//                .inputType(Map.class)
//                .requiresConfirmation(true)
//                .build();
//    }
//
//    private String forward(String toolName, Map<String, Object> args, SessionContext ctx) {
//        ToolCallFrame frame = ToolCallFrame.builder()
//                .callId(ctx.nextCallId())
//                .toolName(toolName)
//                .arguments(args)
//                .virtualRoot(ctx.virtualRoot())
//                .build();
//        return gateway.invoke(ctx.clientId(), frame, Duration.ofSeconds(60));
//    }
//}