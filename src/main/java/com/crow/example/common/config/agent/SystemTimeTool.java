package com.crow.example.common.config.agent;


import org.springframework.ai.tool.annotation.Tool;

import java.time.OffsetDateTime;
import java.time.ZoneId;

public class SystemTimeTool {

    @Tool(description = "获取当前服务器时间与时区，用于计算相对时间")
    public String now() {
        return OffsetDateTime.now(ZoneId.of("Asia/Shanghai")).toString();
    }
}